package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.domain.Ticket.State;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketWorkflowService {
    public static final String VERSION = "patchit-ticket-transition/0";
    private static final Logger LOG = LoggerFactory.getLogger(TicketWorkflowService.class);

    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;
    private final boolean enabled;

    public TicketWorkflowService(JdbcTemplate jdbc, ActiveMembership memberships,
            @Value("${patchit.ticket-workflow.internal-enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.memberships = memberships;
        this.enabled = enabled;
    }

    public record Transition(String contractVersion, UUID ticketId, State fromState, State toState) {
    }

    @Transactional
    public Transition transition(SessionPrincipal actor, UUID ticketId, State from, State to) {
        if (!enabled || actor == null
                || (actor.role() != TenantRole.ASSET_OWNER && actor.role() != TenantRole.ADMINISTRATOR)) {
            throw unavailable();
        }
        memberships.verifyForUpdate(actor);
        UUID tenantId = actor.tenantId();
        UUID principalId = actor.principalId();
        UUID assetId = jdbc.query("""
                SELECT a.asset_id FROM patchit.tickets t
                JOIN patchit.assets a USING (tenant_id, asset_id)
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                FOR UPDATE OF a
                """, (rs, row) -> rs.getObject("asset_id", UUID.class), tenantId, ticketId, principalId)
                .stream().findFirst().orElseThrow(TicketWorkflowService::unavailable);
        State current = jdbc.query("""
                SELECT t.state FROM patchit.tickets t
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                    AND NOT EXISTS (SELECT 1 FROM patchit.asset_retirements d
                        WHERE d.tenant_id = t.tenant_id AND d.asset_id = ?)
                """, (rs, row) -> State.valueOf(rs.getString("state")), tenantId, ticketId, principalId, assetId)
                .stream().findFirst().orElseThrow(TicketWorkflowService::unavailable);
        if (!(from == State.TRIAGE && to == State.IN_PROGRESS)
                && !(from == State.IN_PROGRESS && to == State.AWAITING_RETEST)) {
            LOG.debug("Ticket transition denied: TRANSITION_NOT_ALLOWED");
            throw new IllegalArgumentException("TRANSITION_NOT_ALLOWED");
        }
        if (current != from || jdbc.update("""
                UPDATE patchit.tickets SET state = ?
                WHERE tenant_id = ? AND ticket_id = ? AND assignee_principal_id = ? AND state = ?
                """, to.name(), tenantId, ticketId, principalId, from.name()) != 1) {
            LOG.debug("Ticket transition denied: TRANSITION_CONFLICT");
            throw new IllegalStateException("TRANSITION_CONFLICT");
        }
        int recorded = jdbc.update("""
                INSERT INTO patchit.audit_events
                    (tenant_id, event_id, actor_principal_id, ticket_id, event_type, from_state, to_state)
                VALUES (?, ?, ?, ?, 'TICKET_STATE_CHANGED', ?, ?)
                """, tenantId, UUID.randomUUID(), principalId, ticketId, from.name(), to.name());
        if (recorded != 1) {
            throw new IllegalStateException("Ticket transition audit failed");
        }
        return new Transition(VERSION, ticketId, from, to);
    }

    private static SecurityException unavailable() {
        LOG.debug("Ticket transition denied: RESOURCE_UNAVAILABLE");
        return new SecurityException("Resource unavailable");
    }
}
