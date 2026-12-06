package io.muzoo.ssc.resolve.web;

import io.muzoo.ssc.resolve.domain.AssetFindingLink;
import io.muzoo.ssc.resolve.domain.Ticket;
import io.muzoo.ssc.resolve.domain.Ticket.State;
import io.muzoo.ssc.resolve.domain.TicketActivity;
import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.TenantRole;
import io.muzoo.ssc.resolve.service.TicketActivityService;
import io.muzoo.ssc.resolve.service.TicketCreationService;
import io.muzoo.ssc.resolve.service.TicketWorkflowService;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tickets")
public class TicketManagementController {
    private final ActiveMembership memberships;
    private final TicketCreationService creation;
    private final TicketWorkflowService workflow;
    private final TicketActivityService activity;
    private final JdbcTemplate jdbc;

    public TicketManagementController(ActiveMembership memberships, TicketCreationService creation,
            TicketWorkflowService workflow, TicketActivityService activity, JdbcTemplate jdbc) {
        this.memberships = memberships;
        this.creation = creation;
        this.workflow = workflow;
        this.activity = activity;
        this.jdbc = jdbc;
    }

    public record CreateTicketRequest(UUID assetId, UUID importBatchId, UUID sourceFindingId, String assetRef) {
    }

    public record TransitionRequest(long expectedRevision, State fromState, State toState, UUID requestId) {
    }

    public record NoteRequest(String kind, String text) {
    }

    public record ResolveRequest(long expectedRevision, String outcome, String note) {
    }

    public record RiskAcceptRequest(long expectedRevision, String reason) {
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Ticket> create(@RequestBody CreateTicketRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (body == null || body.assetId() == null || body.importBatchId() == null
                || body.sourceFindingId() == null || body.assetRef() == null || body.assetRef().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "assetId, importBatchId, sourceFindingId, and assetRef are required.");
        }
        Ticket ticket = creation.create(actor, body.assetId(),
                new AssetFindingLink.SourceRevision(body.importBatchId(), body.sourceFindingId(), body.assetRef().trim()));
        return ResponseEntity.status(ticket.outcome() == Ticket.CreationOutcome.CREATED
                        ? HttpStatus.CREATED : HttpStatus.OK)
                .cacheControl(CacheControl.noStore())
                .body(ticket);
    }

    @PostMapping(path = "/{ticketId}/transition", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TicketWorkflowService.TransitionReceipt> transition(
            @PathVariable UUID ticketId, @RequestBody TransitionRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (body == null || body.fromState() == null || body.toState() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fromState and toState are required.");
        }
        UUID requestId = body.requestId() != null ? body.requestId() : UUID.randomUUID();
        var receipt = workflow.transition(actor, ticketId,
                new TicketWorkflowService.TransitionCommand(TicketWorkflowService.COMMAND_VERSION,
                        requestId, body.expectedRevision(), body.fromState(), body.toState()));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(receipt);
    }

    @PostMapping(path = "/{ticketId}/notes", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TicketActivity> addNote(@PathVariable UUID ticketId,
            @RequestBody NoteRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (body == null || body.text() == null || body.text().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Note text is required.");
        }
        TicketActivity.Kind kind = TicketActivity.Kind.WORK_NOTE;
        if ("PROPOSED_FIX".equalsIgnoreCase(body.kind())) {
            kind = TicketActivity.Kind.PROPOSED_FIX;
        }
        TicketActivity saved = activity.append(actor, ticketId,
                new TicketActivity.Command(TicketActivity.VERSION, kind, body.text().trim(), null, null));
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(saved);
    }

    @PostMapping(path = "/{ticketId}/resolve", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional
    public ResponseEntity<Map<String, Object>> resolve(@PathVariable UUID ticketId,
            @RequestBody ResolveRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (actor.role() != TenantRole.ADMINISTRATOR && actor.role() != TenantRole.VERIFIER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator or Verifier role required.");
        }
        memberships.verifyForUpdate(actor);
        if (body == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resolution payload is required.");
        }
        boolean passed = !"FAILED".equalsIgnoreCase(body.outcome());
        State target = passed ? State.RESOLVED : State.IN_PROGRESS;
        var updated = jdbc.query("""
                UPDATE resolve.tickets
                SET state = ?
                WHERE tenant_id = ? AND ticket_id = ? AND state = 'AWAITING_RETEST' AND revision = ?
                RETURNING revision
                """, (rs, row) -> rs.getLong("revision"),
                target.name(), actor.tenantId(), ticketId, body.expectedRevision());
        if (updated.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ticket must be in AWAITING_RETEST at the expected revision.");
        }
        long newRevision = updated.get(0);
        UUID eventId = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO resolve.audit_events
                    (tenant_id, event_id, actor_principal_id, ticket_id, event_type,
                     from_state, to_state, request_id, revision_after)
                VALUES (?, ?, ?, ?, 'TICKET_STATE_CHANGED', 'AWAITING_RETEST', ?, ?, ?)
                """, actor.tenantId(), eventId, actor.principalId(), ticketId,
                target.name(), UUID.randomUUID(), newRevision);
        if (body.note() != null && !body.note().isBlank()) {
            activity.append(actor, ticketId,
                    new TicketActivity.Command(TicketActivity.VERSION, TicketActivity.Kind.WORK_NOTE,
                            (passed ? "[Verified Resolved] " : "[Retest Failed] ") + body.note().trim(),
                            null, null));
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of(
                "ticketId", ticketId.toString(),
                "state", target.name(),
                "revision", newRevision));
    }

    @PostMapping(path = "/{ticketId}/risk-accept", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @Transactional
    public ResponseEntity<Map<String, Object>> riskAccept(@PathVariable UUID ticketId,
            @RequestBody RiskAcceptRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (actor.role() != TenantRole.ADMINISTRATOR && actor.role() != TenantRole.RISK_APPROVER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Administrator or Risk Approver role required.");
        }
        memberships.verifyForUpdate(actor);
        if (body == null || body.reason() == null || body.reason().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Risk acceptance reason is required.");
        }
        var current = jdbc.query("""
                SELECT state FROM resolve.tickets
                WHERE tenant_id = ? AND ticket_id = ? AND revision = ?
                  AND state IN ('TRIAGE', 'IN_PROGRESS', 'AWAITING_RETEST')
                FOR UPDATE
                """, (rs, row) -> rs.getString("state"),
                actor.tenantId(), ticketId, body.expectedRevision());
        if (current.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Open ticket at expected revision not found.");
        }
        String fromState = current.get(0);
        long newRevision = jdbc.queryForObject("""
                UPDATE resolve.tickets
                SET state = 'RISK_ACCEPTED'
                WHERE tenant_id = ? AND ticket_id = ? AND revision = ?
                RETURNING revision
                """, Long.class, actor.tenantId(), ticketId, body.expectedRevision());
        jdbc.update("""
                INSERT INTO resolve.audit_events
                    (tenant_id, event_id, actor_principal_id, ticket_id, event_type,
                     from_state, to_state, request_id, revision_after)
                VALUES (?, ?, ?, ?, 'TICKET_STATE_CHANGED', ?, 'RISK_ACCEPTED', ?, ?)
                """, actor.tenantId(), UUID.randomUUID(), actor.principalId(), ticketId,
                fromState, UUID.randomUUID(), newRevision);
        activity.append(actor, ticketId,
                new TicketActivity.Command(TicketActivity.VERSION, TicketActivity.Kind.WORK_NOTE,
                        "[Risk Accepted] " + body.reason().trim(), null, null));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of(
                "ticketId", ticketId.toString(),
                "state", State.RISK_ACCEPTED.name(),
                "revision", newRevision));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Invalid ticket request."));
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String, String>> conflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Ticket conflict."));
    }

    @ExceptionHandler(SecurityException.class)
    ResponseEntity<Map<String, String>> denied(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Access denied."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> statusError(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getReason() != null ? ex.getReason() : "Request failed."));
    }
}
