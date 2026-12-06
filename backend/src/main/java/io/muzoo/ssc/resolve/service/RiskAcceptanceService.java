package io.muzoo.ssc.resolve.service;

import io.muzoo.ssc.resolve.domain.RiskAcceptance;
import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

public final class RiskAcceptanceService {
    private static final Logger LOG = LoggerFactory.getLogger(RiskAcceptanceService.class);

    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;
    private final TransactionTemplate transactions;
    private final Clock clock;

    public RiskAcceptanceService(JdbcTemplate jdbc, ActiveMembership memberships,
            TransactionTemplate transactions, Clock clock) {
        this.jdbc = jdbc;
        this.memberships = memberships;
        this.transactions = transactions;
        this.clock = clock;
    }

    private record TicketScope(long revision, UUID ownerId, boolean open) {
    }

    private record StoredAcceptance(RiskAcceptance acceptance, String reason) {
        boolean matches(UUID approverId, RiskAcceptance.Command command) {
            return acceptance.approverId().equals(approverId)
                    && acceptance.ticketRevision() == command.expectedRevision()
                    && acceptance.ownerId().equals(command.ownerId())
                    && acceptance.expiresAt().equals(command.expiresAt()) && reason.equals(command.reason());
        }
    }

    public RiskAcceptance.Receipt accept(SessionPrincipal actor, UUID ticketId, RiskAcceptance.Command command) {
        requireApprover(actor);
        if (command == null) {
            throw invalid("INVALID_RISK_COMMAND");
        }
        return transactions.execute(transaction -> acceptLocked(actor, ticketId, command));
    }

    public boolean hasActiveException(SessionPrincipal actor, UUID ticketId) {
        requireApprover(actor);
        return Boolean.TRUE.equals(transactions.execute(transaction -> {
            TicketScope scope = lockScope(actor, ticketId);
            return scope.open() && active(actor.tenantId(), ticketId, scope.revision(), now());
        }));
    }

    private RiskAcceptance.Receipt acceptLocked(SessionPrincipal actor, UUID ticketId,
            RiskAcceptance.Command command) {
        UUID tenantId = actor.tenantId();
        UUID approverId = actor.principalId();
        TicketScope scope = lockScope(actor, ticketId);
        var previous = jdbc.query("""
                SELECT ticket_revision, approver_id, owner_id, reason, approved_at, expires_at
                FROM resolve.risk_acceptances WHERE tenant_id = ? AND ticket_id = ? AND acceptance_id = ?
                """, (rs, row) -> new StoredAcceptance(new RiskAcceptance(ticketId, command.acceptanceId(),
                rs.getLong("ticket_revision"), rs.getObject("approver_id", UUID.class),
                rs.getObject("owner_id", UUID.class), rs.getObject("approved_at", OffsetDateTime.class).toInstant(),
                rs.getObject("expires_at", OffsetDateTime.class).toInstant()), rs.getString("reason")),
                tenantId, ticketId, command.acceptanceId()).stream().findFirst();
        if (previous.isPresent()) {
            var prior = previous.get();
            if (prior.matches(approverId, command)) {
                return new RiskAcceptance.Receipt(prior.acceptance(), true);
            }
            throw conflict();
        }
        if (!scope.open() || scope.revision() != command.expectedRevision()
                || !command.ownerId().equals(scope.ownerId()) || approverId.equals(scope.ownerId())) {
            throw conflict();
        }
        Instant approvedAt = now();
        if (!command.expiresAt().isAfter(approvedAt)
                || command.expiresAt().isAfter(approvedAt.plus(RiskAcceptance.MAX_DURATION))) {
            throw invalid("RISK_EXPIRY_OUT_OF_RANGE");
        }
        var starts = approvedAt.atOffset(ZoneOffset.UTC);
        var ends = command.expiresAt().atOffset(ZoneOffset.UTC);
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM resolve.risk_acceptances
                    WHERE tenant_id = ? AND ticket_id = ? AND ticket_revision = ?
                        AND approved_at < ? AND expires_at > ?)
                """, Boolean.class, tenantId, ticketId, scope.revision(), ends, starts))) {
            throw conflict();
        }
        UUID auditId = UUID.randomUUID();
        int audited = jdbc.update("""
                INSERT INTO resolve.audit_events (tenant_id, event_id, actor_principal_id, ticket_id, event_type)
                VALUES (?, ?, ?, ?, 'RISK_EXCEPTION_RECORDED')
                """, tenantId, auditId, approverId, ticketId);
        if (audited != 1) {
            throw new IllegalStateException("Risk exception audit failed");
        }
        int inserted = jdbc.update("""
                INSERT INTO resolve.risk_acceptances (
                    tenant_id, ticket_id, acceptance_id, ticket_revision, approver_id, owner_id,
                    audit_event_id, reason, approved_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, tenantId, ticketId, command.acceptanceId(), scope.revision(), approverId, scope.ownerId(),
                auditId, command.reason(), starts, ends);
        if (inserted != 1) {
            throw new IllegalStateException("Risk exception persistence failed");
        }
        return new RiskAcceptance.Receipt(new RiskAcceptance(ticketId, command.acceptanceId(), scope.revision(),
                approverId, scope.ownerId(), approvedAt, command.expiresAt()), false);
    }

    private TicketScope lockScope(SessionPrincipal actor, UUID ticketId) {
        memberships.verifyForUpdate(actor);
        UUID tenantId = actor.tenantId();
        UUID assetId = jdbc.query("""
                SELECT a.asset_id FROM resolve.tickets t JOIN resolve.assets a USING (tenant_id, asset_id)
                WHERE t.tenant_id = ? AND t.ticket_id = ? FOR NO KEY UPDATE OF a
                """, (rs, row) -> rs.getObject("asset_id", UUID.class), tenantId, ticketId).stream()
                .findFirst().orElseThrow(RiskAcceptanceService::unavailable);
        return jdbc.query("""
                SELECT t.revision, t.assignee_principal_id,
                    t.state IN ('TRIAGE', 'IN_PROGRESS', 'AWAITING_RETEST')
                        AND m.active AND NOT p.disabled AS open
                FROM resolve.tickets t
                JOIN resolve.memberships m ON (m.tenant_id, m.principal_id) =
                    (t.tenant_id, t.assignee_principal_id)
                JOIN resolve.principals p USING (principal_id)
                WHERE t.tenant_id = ? AND t.ticket_id = ?
                    AND NOT EXISTS (SELECT 1 FROM resolve.asset_retirements r
                        WHERE r.tenant_id = t.tenant_id AND r.asset_id = ?)
                FOR NO KEY UPDATE OF t
                """, (rs, row) -> new TicketScope(rs.getLong("revision"),
                rs.getObject("assignee_principal_id", UUID.class), rs.getBoolean("open")),
                tenantId, ticketId, assetId).stream().findFirst().orElseThrow(RiskAcceptanceService::unavailable);
    }

    private boolean active(UUID tenantId, UUID ticketId, long revision, Instant instant) {
        var at = instant.atOffset(ZoneOffset.UTC);
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM resolve.risk_acceptances
                    WHERE tenant_id = ? AND ticket_id = ? AND ticket_revision = ?
                        AND approved_at <= ? AND expires_at > ?)
                """, Boolean.class, tenantId, ticketId, revision, at, at));
    }

    private Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    private static void requireApprover(SessionPrincipal actor) {
        if (actor == null || actor.role() != TenantRole.RISK_APPROVER) {
            throw unavailable();
        }
    }

    private static SecurityException unavailable() {
        LOG.debug("Risk exception denied: RESOURCE_UNAVAILABLE");
        return new SecurityException("Resource unavailable");
    }

    private static IllegalArgumentException invalid(String reason) {
        LOG.debug("Risk exception denied: {}", reason);
        return new IllegalArgumentException(reason);
    }

    private static ResponseStatusException conflict() {
        LOG.debug("Risk exception denied: RISK_EXCEPTION_CONFLICT");
        return new ResponseStatusException(HttpStatus.CONFLICT, "RISK_EXCEPTION_CONFLICT");
    }
}
