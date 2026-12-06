package io.muzoo.ssc.resolve.service;

import io.muzoo.ssc.resolve.domain.RetestRequest;
import io.muzoo.ssc.resolve.domain.Ticket.State;
import io.muzoo.ssc.resolve.domain.Verification;
import io.muzoo.ssc.resolve.repository.VerificationRepository;
import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

public final class RetestService {
    private static final Logger LOG = LoggerFactory.getLogger(RetestService.class);

    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;
    private final TransactionTemplate transactions;
    private final VerificationRepository verifications;

    public RetestService(JdbcTemplate jdbc, ActiveMembership memberships, TransactionTemplate transactions) {
        this.jdbc = jdbc;
        this.memberships = memberships;
        this.transactions = transactions;
        this.verifications = new VerificationRepository(jdbc);
    }

    private record TicketVersion(State state, long revision) {
    }

    public RetestRequest.Receipt submit(SessionPrincipal actor, UUID ticketId, RetestRequest.Command command) {
        if (actor == null || (actor.role() != TenantRole.ASSET_OWNER && actor.role() != TenantRole.ADMINISTRATOR)) {
            throw unavailable();
        }
        if (command == null) {
            LOG.debug("Retest denied: INVALID_RETEST_REQUEST");
            throw new IllegalArgumentException("INVALID_RETEST_REQUEST");
        }
        if (actor.principalId().equals(command.verifierId())) {
            LOG.debug("Retest denied: REVIEWER_MUST_BE_INDEPENDENT");
            throw new IllegalArgumentException("REVIEWER_MUST_BE_INDEPENDENT");
        }
        return transactions.execute(transaction -> submitLocked(actor, ticketId, command));
    }

    private RetestRequest.Receipt submitLocked(SessionPrincipal actor, UUID ticketId, RetestRequest.Command command) {
        memberships.verifyForUpdate(actor);
        TicketVersion ticket = lockTicket(actor, ticketId, actor.principalId());
        Optional<RetestRequest> previous = request(actor.tenantId(), ticketId, command.requestId());
        if (previous.isPresent()) {
            RetestRequest prior = previous.get();
            if (prior.submitterId().equals(actor.principalId()) && prior.verifierId().equals(command.verifierId())
                    && prior.evidenceRef().equals(command.evidenceRef())
                    && prior.revision() - 1 == command.expectedRevision()) {
                return new RetestRequest.Receipt(prior, true);
            }
            throw conflict();
        }
        if (ticket.state() != State.IN_PROGRESS || ticket.revision() != command.expectedRevision()) {
            throw conflict();
        }

        memberships.verifyForUpdate(actor.tenantId(), command.verifierId(), TenantRole.VERIFIER);
        long revision = transition(actor, ticketId, ticket, State.AWAITING_RETEST, command.requestId());
        OffsetDateTime time = jdbc.queryForObject("""
                INSERT INTO resolve.retest_requests
                    (tenant_id, ticket_id, request_id, submitter_id, verifier_id, evidence_ref, ticket_revision)
                VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING submitted_at
                """, OffsetDateTime.class, actor.tenantId(), ticketId, command.requestId(), actor.principalId(),
                command.verifierId(), command.evidenceRef(), revision);
        return new RetestRequest.Receipt(new RetestRequest(ticketId, command.requestId(), actor.principalId(),
                command.verifierId(), command.evidenceRef(), time.toInstant(), revision), false);
    }

    public Verification.Receipt recordVerification(SessionPrincipal actor, UUID ticketId, Verification.Command command) {
        if (actor == null || actor.role() != TenantRole.VERIFIER) {
            throw unavailable();
        }
        if (command == null) {
            LOG.debug("Retest denied: INVALID_VERIFICATION_COMMAND");
            throw new IllegalArgumentException("INVALID_VERIFICATION_COMMAND");
        }
        return transactions.execute(transaction -> verifyLocked(actor, ticketId, command));
    }

    private Verification.Receipt verifyLocked(SessionPrincipal actor, UUID ticketId, Verification.Command command) {
        memberships.verifyForUpdate(actor);
        UUID tenantId = actor.tenantId();
        UUID verifierId = actor.principalId();
        RetestRequest request = request(tenantId, ticketId, command.requestId())
                .filter(submission -> submission.verifierId().equals(verifierId)
                        && !submission.submitterId().equals(verifierId))
                .orElseThrow(RetestService::unavailable);
        TicketVersion ticket = lockTicket(actor, ticketId, request.submitterId());
        Optional<Verification> previous = verifications.find(tenantId, ticketId, request.requestId(), verifierId);
        if (previous.isPresent()) {
            Verification prior = previous.get();
            if (prior.verificationId().equals(command.verificationId())
                    && prior.revision() - 1 == command.expectedRevision() && prior.method() == command.method()
                    && prior.observedAt().equals(command.observedAt()) && prior.outcome() == command.outcome()
                    && prior.evidenceRef().equals(command.evidenceRef())
                    && prior.policyVersion().equals(command.policyVersion())) {
                return new Verification.Receipt(prior, true);
            }
            throw conflict();
        }
        if (ticket.state() != State.AWAITING_RETEST || ticket.revision() != request.revision()
                || ticket.revision() != command.expectedRevision()) {
            throw conflict();
        }
        var recordedAt = jdbc.queryForObject("SELECT clock_timestamp()", OffsetDateTime.class).toInstant();
        if (request.evidenceRef().equals(command.evidenceRef()) || command.observedAt().isBefore(request.submittedAt())
                || command.observedAt().isAfter(recordedAt)) {
            LOG.debug("Retest denied: INVALID_VERIFICATION_EVIDENCE");
            throw new IllegalArgumentException("INVALID_VERIFICATION_EVIDENCE");
        }
        State target = command.outcome() == Verification.Outcome.PASSED ? State.RESOLVED : State.IN_PROGRESS;
        long revision = transition(actor, ticketId, ticket, target, command.verificationId());
        var result = new Verification(ticketId, request.requestId(), command.verificationId(), verifierId,
                command.method(), command.observedAt(), recordedAt, command.outcome(), command.evidenceRef(),
                command.policyVersion(), revision);
        verifications.insert(tenantId, result);
        return new Verification.Receipt(result, false);
    }

    private TicketVersion lockTicket(SessionPrincipal actor, UUID ticketId, UUID assigneeId) {
        UUID tenantId = actor.tenantId();
        UUID assetId = jdbc.query("""
                SELECT a.asset_id FROM resolve.tickets t
                JOIN resolve.assets a USING (tenant_id, asset_id)
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                FOR NO KEY UPDATE OF a
                """, (rs, row) -> rs.getObject("asset_id", UUID.class), tenantId, ticketId, assigneeId)
                .stream().findFirst().orElseThrow(RetestService::unavailable);
        return jdbc.query("""
                SELECT t.state, t.revision FROM resolve.tickets t
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                    AND NOT EXISTS (SELECT 1 FROM resolve.asset_retirements r
                        WHERE r.tenant_id = t.tenant_id AND r.asset_id = ?)
                FOR NO KEY UPDATE OF t
                """, (rs, row) -> new TicketVersion(State.valueOf(rs.getString("state")),
                rs.getLong("revision")),
                tenantId, ticketId, assigneeId, assetId).stream().findFirst().orElseThrow(RetestService::unavailable);
    }

    private Optional<RetestRequest> request(UUID tenantId, UUID ticketId, UUID requestId) {
        return jdbc.query("""
                SELECT submitter_id, verifier_id, evidence_ref, submitted_at, ticket_revision
                FROM resolve.retest_requests WHERE tenant_id = ? AND ticket_id = ? AND request_id = ?
                """, (rs, row) -> new RetestRequest(ticketId, requestId, rs.getObject("submitter_id", UUID.class),
                rs.getObject("verifier_id", UUID.class), rs.getString("evidence_ref"),
                rs.getObject("submitted_at", OffsetDateTime.class).toInstant(), rs.getLong("ticket_revision")),
                tenantId, ticketId, requestId).stream().findFirst();
    }

    private long transition(SessionPrincipal actor, UUID ticketId, TicketVersion ticket, State target, UUID requestId) {
        UUID tenantId = actor.tenantId();
        boolean keyUsed = Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM resolve.audit_events
                    WHERE tenant_id = ? AND ticket_id = ? AND request_id = ?)
                """, Boolean.class, tenantId, ticketId, requestId));
        if (keyUsed) {
            throw conflict();
        }
        long revision = jdbc.query("""
                UPDATE resolve.tickets SET state = ?
                WHERE tenant_id = ? AND ticket_id = ? AND revision = ? AND state = ?
                RETURNING revision
                """, (rs, row) -> rs.getLong("revision"), target.name(), tenantId, ticketId, ticket.revision(),
                ticket.state().name()).stream().findFirst().orElseThrow(RetestService::conflict);
        int recorded = jdbc.update("""
                INSERT INTO resolve.audit_events
                    (tenant_id, event_id, actor_principal_id, ticket_id, event_type, from_state, to_state,
                     request_id, revision_after)
                VALUES (?, ?, ?, ?, 'TICKET_STATE_CHANGED', ?, ?, ?, ?)
                """, tenantId, UUID.randomUUID(), actor.principalId(), ticketId, ticket.state().name(),
                target.name(), requestId, revision);
        if (recorded != 1) {
            throw new IllegalStateException("Retest audit failed");
        }
        return revision;
    }

    private static ResponseStatusException conflict() {
        LOG.debug("Retest denied: RETEST_CONFLICT");
        return new ResponseStatusException(HttpStatus.CONFLICT, "RETEST_CONFLICT");
    }

    private static SecurityException unavailable() {
        LOG.debug("Retest denied: RESOURCE_UNAVAILABLE");
        return new SecurityException("Resource unavailable");
    }
}
