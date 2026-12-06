package io.muzoo.ssc.resolve.service;

import io.muzoo.ssc.resolve.domain.Ticket.State;
import io.muzoo.ssc.resolve.domain.TicketRecurrence;
import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TicketWorkflowService {
    public static final String VERSION = "resolve-ticket-transition/0";
    public static final String COMMAND_VERSION = "resolve-ticket-transition-command/0";
    private static final long MAX_REVISION = 9_007_199_254_740_991L;
    private static final Logger LOG = LoggerFactory.getLogger(TicketWorkflowService.class);

    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;
    private final boolean enabled;

    @Value("${resolve.ticket-recurrence.internal-enabled:false}")
    private boolean recurrenceEnabled;

    public TicketWorkflowService(JdbcTemplate jdbc, ActiveMembership memberships,
            @Value("${resolve.ticket-workflow.internal-enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.memberships = memberships;
        this.enabled = enabled;
    }

    public record Transition(String contractVersion, UUID ticketId, State fromState, State toState) {
    }

    public record TransitionCommand(String contractVersion, UUID requestId, Long expectedRevision,
                                    State fromState, State toState) {
        public TransitionCommand {
            if (!COMMAND_VERSION.equals(contractVersion) || requestId == null || expectedRevision == null
                    || expectedRevision < 0 || expectedRevision >= MAX_REVISION || !legal(fromState, toState)) {
                throw new IllegalArgumentException("INVALID_TRANSITION_COMMAND");
            }
        }
    }

    public record TransitionReceipt(UUID ticketId, UUID requestId, long revision,
                                    State fromState, State toState, boolean replayed) {
    }

    private record TicketVersion(State state, long revision) {
    }

    private record RecordedTransition(UUID actorId, long revision, State from, State to) {
        boolean matches(UUID principalId, TransitionCommand command) {
            return actorId.equals(principalId) && revision - 1 == command.expectedRevision()
                    && from == command.fromState() && to == command.toState();
        }
    }

    @Transactional
    public Transition transition(SessionPrincipal actor, UUID ticketId, State from, State to) {
        TicketVersion current = lockAssignedTicket(actor, ticketId);
        if (!legal(from, to)) {
            LOG.debug("Ticket transition denied: TRANSITION_NOT_ALLOWED");
            throw new IllegalArgumentException("TRANSITION_NOT_ALLOWED");
        }
        apply(actor, ticketId, current, new TransitionCommand(COMMAND_VERSION, UUID.randomUUID(),
                current.revision(), from, to));
        return new Transition(VERSION, ticketId, from, to);
    }

    @Transactional
    public TransitionReceipt transition(SessionPrincipal actor, UUID ticketId, TransitionCommand command) {
        TicketVersion current = lockAssignedTicket(actor, ticketId);
        if (command == null) {
            throw new IllegalArgumentException("INVALID_TRANSITION_COMMAND");
        }
        var prior = jdbc.query("""
                SELECT actor_principal_id, revision_after, from_state, to_state
                FROM resolve.audit_events WHERE tenant_id = ? AND ticket_id = ? AND request_id = ?
                """, (rs, row) -> new RecordedTransition(rs.getObject("actor_principal_id", UUID.class),
                rs.getLong("revision_after"), State.valueOf(rs.getString("from_state")),
                State.valueOf(rs.getString("to_state"))), actor.tenantId(), ticketId, command.requestId())
                .stream().findFirst();
        try {
            if (prior.isPresent()) {
                var recorded = prior.get();
                if (!recorded.matches(actor.principalId(), command)) {
                    throw conflict();
                }
                return new TransitionReceipt(ticketId, command.requestId(), recorded.revision(),
                        recorded.from(), recorded.to(), true);
            }
            return apply(actor, ticketId, current, command);
        } catch (TransitionConflict conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, conflict.getMessage());
        }
    }

    public boolean allowsAssignedWork(SessionPrincipal actor) {
        return enabled && actor != null
                && (actor.role() == TenantRole.ASSET_OWNER || actor.role() == TenantRole.ADMINISTRATOR);
    }

    private TicketVersion lockAssignedTicket(SessionPrincipal actor, UUID ticketId) {
        if (!allowsAssignedWork(actor)) {
            throw unavailable();
        }
        memberships.verifyForUpdate(actor);
        return lockTicket(actor.tenantId(), ticketId, actor.principalId());
    }

    private TicketVersion lockTicket(UUID tenantId, UUID ticketId, UUID principalId) {
        UUID assetId = jdbc.query("""
                SELECT a.asset_id FROM resolve.tickets t
                JOIN resolve.assets a USING (tenant_id, asset_id)
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                FOR NO KEY UPDATE OF a
                """, (rs, row) -> rs.getObject("asset_id", UUID.class), tenantId, ticketId, principalId)
                .stream().findFirst().orElseThrow(TicketWorkflowService::unavailable);
        return jdbc.query("""
                SELECT t.state, t.revision FROM resolve.tickets t
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                    AND NOT EXISTS (SELECT 1 FROM resolve.asset_retirements d
                        WHERE d.tenant_id = t.tenant_id AND d.asset_id = ?)
                FOR NO KEY UPDATE OF t
                """, (rs, row) -> new TicketVersion(State.valueOf(rs.getString("state")), rs.getLong("revision")),
                tenantId, ticketId, principalId, assetId)
                .stream().findFirst().orElseThrow(TicketWorkflowService::unavailable);
    }

    private TransitionReceipt apply(SessionPrincipal actor, UUID ticketId, TicketVersion current,
            TransitionCommand command) {
        if (current.state() != command.fromState() || current.revision() != command.expectedRevision()) {
            throw conflict();
        }
        UUID tenantId = actor.tenantId();
        UUID principalId = actor.principalId();
        long revision = jdbc.query("""
                UPDATE resolve.tickets SET state = ?
                WHERE tenant_id = ? AND ticket_id = ? AND assignee_principal_id = ? AND revision = ? AND state = ?
                RETURNING revision
                """, (rs, row) -> rs.getLong("revision"), command.toState().name(), tenantId, ticketId,
                principalId, current.revision(), current.state().name())
                .stream().findFirst().orElseThrow(TicketWorkflowService::conflict);
        int recorded = jdbc.update("""
                INSERT INTO resolve.audit_events
                    (tenant_id, event_id, actor_principal_id, ticket_id, event_type, from_state, to_state,
                     request_id, revision_after)
                VALUES (?, ?, ?, ?, 'TICKET_STATE_CHANGED', ?, ?, ?, ?)
                """, tenantId, UUID.randomUUID(), principalId, ticketId, command.fromState().name(),
                command.toState().name(), command.requestId(), revision);
        if (recorded != 1) {
            throw new IllegalStateException("Ticket transition audit failed");
        }
        return new TransitionReceipt(ticketId, command.requestId(), revision, command.fromState(), command.toState(), false);
    }

    private record VerifiedFix(UUID assigneeId, long revision, String fixEvidence, String verificationEvidence) {
    }

    private record Recurrence(UUID occurrenceId, UUID verificationId, UUID actorId, String evidenceRef,
                              long revision) {
        boolean matches(UUID principalId, TicketRecurrence.Command command) {
            return occurrenceId.equals(command.occurrenceId()) && verificationId.equals(command.verificationId())
                    && actorId.equals(principalId) && evidenceRef.equals(command.evidenceRef())
                    && revision - 1 == command.expectedRevision();
        }

        TicketRecurrence.Receipt receipt(UUID ticketId, boolean replayed) {
            return new TicketRecurrence.Receipt(ticketId, occurrenceId, verificationId, revision, replayed);
        }
    }

    @Transactional
    public TicketRecurrence.Receipt reopen(SessionPrincipal actor, UUID ticketId, TicketRecurrence.Command command) {
        if (!recurrenceEnabled || actor == null || actor.role() != TenantRole.VERIFIER) {
            throw unavailable();
        }
        if (command == null) {
            LOG.debug("Ticket recurrence denied: INVALID_RECURRENCE_COMMAND");
            throw new IllegalArgumentException("INVALID_RECURRENCE_COMMAND");
        }
        memberships.verifyForUpdate(actor);
        UUID tenantId = actor.tenantId();
        UUID principalId = actor.principalId();
        var fix = jdbc.query("""
                SELECT r.submitter_id, v.ticket_revision, r.evidence_ref AS fix_evidence,
                       v.evidence_ref AS verification_evidence
                FROM resolve.verifications v
                JOIN resolve.retest_requests r USING (tenant_id, ticket_id, request_id)
                WHERE v.tenant_id = ? AND v.ticket_id = ? AND v.verification_id = ?
                    AND v.verifier_id = ? AND v.outcome = 'PASSED'
                """, (rs, row) -> new VerifiedFix(rs.getObject("submitter_id", UUID.class),
                rs.getLong("ticket_revision"), rs.getString("fix_evidence"), rs.getString("verification_evidence")),
                tenantId, ticketId, command.verificationId(), principalId).stream()
                .findFirst().orElseThrow(TicketWorkflowService::unavailable);
        var current = lockTicket(tenantId, ticketId, fix.assigneeId());
        var recorded = jdbc.query("""
                SELECT occurrence_id, verification_id, actor_principal_id, evidence_ref, ticket_revision
                FROM resolve.ticket_recurrences
                WHERE tenant_id = ? AND ticket_id = ? AND occurrence_id = ?
                """, (rs, row) -> new Recurrence(rs.getObject("occurrence_id", UUID.class),
                rs.getObject("verification_id", UUID.class), rs.getObject("actor_principal_id", UUID.class),
                rs.getString("evidence_ref"), rs.getLong("ticket_revision")), tenantId, ticketId,
                command.occurrenceId()).stream().findFirst();
        if (recorded.isPresent()) {
            var prior = recorded.get();
            if (prior.matches(principalId, command)) {
                return prior.receipt(ticketId, true);
            }
            throw recurrenceConflict();
        }
        if (current.state() != State.RESOLVED || current.revision() != fix.revision()
                || current.revision() != command.expectedRevision()
                || command.evidenceRef().equals(fix.fixEvidence())
                || command.evidenceRef().equals(fix.verificationEvidence())) {
            throw recurrenceConflict();
        }
        if (Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM resolve.audit_events
                    WHERE tenant_id = ? AND ticket_id = ? AND request_id = ?)
                OR EXISTS (SELECT 1 FROM resolve.ticket_recurrences
                    WHERE tenant_id = ? AND ticket_id = ? AND evidence_ref = ?)
                """, Boolean.class, tenantId, ticketId, command.occurrenceId(), tenantId, ticketId,
                command.evidenceRef()))) {
            throw recurrenceConflict();
        }
        long revision = jdbc.query("""
                UPDATE resolve.tickets SET state = 'IN_PROGRESS'
                WHERE tenant_id = ? AND ticket_id = ? AND revision = ? AND state = 'RESOLVED'
                RETURNING revision
                """, (rs, row) -> rs.getLong("revision"), tenantId, ticketId, current.revision())
                .stream().findFirst().orElseThrow(TicketWorkflowService::recurrenceConflict);
        UUID auditId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO resolve.audit_events
                    (tenant_id, event_id, actor_principal_id, ticket_id, event_type,
                     from_state, to_state, request_id, revision_after)
                VALUES (?, ?, ?, ?, 'TICKET_STATE_CHANGED', 'RESOLVED', 'IN_PROGRESS', ?, ?)
                """, tenantId, auditId, principalId, ticketId, command.occurrenceId(), revision);
        jdbc.update("""
                INSERT INTO resolve.ticket_recurrences
                    (tenant_id, ticket_id, occurrence_id, verification_id, actor_principal_id,
                     audit_event_id, evidence_ref, ticket_revision)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, tenantId, ticketId, command.occurrenceId(), command.verificationId(), principalId,
                auditId, command.evidenceRef(), revision);
        return new Recurrence(command.occurrenceId(), command.verificationId(), principalId, command.evidenceRef(),
                revision).receipt(ticketId, false);
    }

    private static ResponseStatusException recurrenceConflict() {
        LOG.debug("Ticket recurrence denied: RECURRENCE_CONFLICT");
        return new ResponseStatusException(HttpStatus.CONFLICT, "RECURRENCE_CONFLICT");
    }

    private static boolean legal(State from, State to) {
        return (from == State.TRIAGE && to == State.IN_PROGRESS)
                || (from == State.IN_PROGRESS && to == State.AWAITING_RETEST);
    }

    private static TransitionConflict conflict() {
        LOG.debug("Ticket transition denied: TRANSITION_CONFLICT");
        return new TransitionConflict();
    }

    private static final class TransitionConflict extends IllegalStateException {
        private TransitionConflict() {
            super("TRANSITION_CONFLICT");
        }
    }

    private static SecurityException unavailable() {
        LOG.debug("Ticket transition denied: RESOURCE_UNAVAILABLE");
        return new SecurityException("Resource unavailable");
    }
}
