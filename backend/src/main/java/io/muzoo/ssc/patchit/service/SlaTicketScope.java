package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

final class SlaTicketScope {
    record Ticket(UUID tenantId, UUID ticketId, String state, Instant dueAt) {
        boolean open() {
            return !state.equals("RESOLVED") && !state.equals("RISK_ACCEPTED");
        }
    }

    private static final System.Logger LOG = System.getLogger(SlaTicketScope.class.getName());

    final JdbcTemplate jdbc;
    final TransactionTemplate transaction;
    private final ActiveMembership memberships;
    private final Clock clock;

    SlaTicketScope(JdbcTemplate jdbc, TransactionTemplate transaction, ActiveMembership memberships, Clock clock) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.transaction = Objects.requireNonNull(transaction);
        this.memberships = Objects.requireNonNull(memberships);
        this.clock = Objects.requireNonNull(clock);
    }

    Ticket lock(SessionPrincipal actor, UUID ticketId) {
        if (actor == null || actor.role() != TenantRole.ADMINISTRATOR || ticketId == null) {
            throw unavailable();
        }
        try {
            memberships.verifyForUpdate(actor);
        } catch (ResponseStatusException denied) {
            throw unavailable();
        }
        return jdbc.query("""
                SELECT t.state, r.due_at
                FROM patchit.tickets t
                LEFT JOIN patchit.source_import_records r
                  ON r.tenant_id = t.tenant_id AND r.import_batch_id = t.import_batch_id
                 AND r.source_issuer = t.source_issuer AND r.source_finding_id = t.source_finding_id
                 AND r.asset_ref = t.binding_asset_ref
                WHERE t.tenant_id = ? AND t.ticket_id = ?
                FOR UPDATE OF t
                """, (row, index) -> {
                    OffsetDateTime due = row.getObject("due_at", OffsetDateTime.class);
                    return new Ticket(actor.tenantId(), ticketId, row.getString("state"),
                            due == null ? null : due.toInstant());
                }, actor.tenantId(), ticketId).stream().findFirst().orElseThrow(SlaTicketScope::unavailable);
    }

    static SecurityException unavailable() {
        LOG.log(System.Logger.Level.DEBUG, "SLA_TICKET_SCOPE_UNAVAILABLE");
        return new SecurityException("Resource unavailable");
    }

    Instant now() {
        return clock.instant().truncatedTo(ChronoUnit.MICROS);
    }

    static OffsetDateTime timestamp(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
