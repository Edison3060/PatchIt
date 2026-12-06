package io.muzoo.ssc.resolve.service;

import io.muzoo.ssc.resolve.domain.TicketActivity;
import io.muzoo.ssc.resolve.domain.TicketActivity.Command;
import io.muzoo.ssc.resolve.domain.TicketActivity.Kind;
import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketActivityService {
    private static final Logger LOG = LoggerFactory.getLogger(TicketActivityService.class);

    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;
    private final boolean enabled;

    public TicketActivityService(JdbcTemplate jdbc, ActiveMembership memberships,
            @Value("${resolve.ticket-workflow.internal-enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.memberships = memberships;
        this.enabled = enabled;
    }

    @Transactional
    public TicketActivity append(SessionPrincipal actor, UUID ticketId, Command command) {
        authorize(actor);
        UUID tenantId = actor.tenantId();
        UUID principalId = actor.principalId();
        UUID assetId = jdbc.query("""
                SELECT a.asset_id FROM resolve.tickets t
                JOIN resolve.assets a USING (tenant_id, asset_id)
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                FOR NO KEY UPDATE OF a
                """, (rs, row) -> rs.getObject("asset_id", UUID.class), tenantId, ticketId, principalId)
                .stream().findFirst().orElseThrow(TicketActivityService::unavailable);
        var eligible = jdbc.query("""
                SELECT t.ticket_id FROM resolve.tickets t
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                    AND NOT EXISTS (SELECT 1 FROM resolve.asset_retirements d
                        WHERE d.tenant_id = t.tenant_id AND d.asset_id = ?)
                FOR NO KEY UPDATE OF t
                """, (rs, row) -> rs.getObject("ticket_id", UUID.class), tenantId, ticketId, principalId, assetId);
        if (eligible.isEmpty()) {
            throw unavailable();
        }
        if (command == null) {
            throw new IllegalArgumentException("INVALID_TICKET_ACTIVITY");
        }
        UUID activityId = UUID.randomUUID();
        int recorded = jdbc.update("""
                INSERT INTO resolve.audit_events (tenant_id, event_id, actor_principal_id, ticket_id, event_type)
                VALUES (?, ?, ?, ?, 'TICKET_ACTIVITY_ADDED')
                """, tenantId, activityId, principalId, ticketId);
        if (recorded != 1) {
            throw new IllegalStateException("Ticket activity audit failed");
        }
        return jdbc.queryForObject("""
                INSERT INTO resolve.ticket_activities
                    (tenant_id, activity_id, ticket_id, actor_principal_id, activity_kind, body_text, filename, size_bytes)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING *
                """, TicketActivityService::readActivity, tenantId, activityId, ticketId, principalId,
                command.kind().name(), command.text(), command.filename(), command.sizeBytes());
    }

    @Transactional
    public List<TicketActivity> feed(SessionPrincipal actor, UUID ticketId, long afterSequence) {
        authorize(actor);
        Integer eligible = jdbc.queryForObject("""
                SELECT count(*) FROM resolve.tickets
                WHERE tenant_id = ? AND ticket_id = ? AND assignee_principal_id = ?
                """, Integer.class, actor.tenantId(), ticketId, actor.principalId());
        if (eligible == null || eligible != 1) {
            throw unavailable();
        }
        if (afterSequence < 0) {
            throw new IllegalArgumentException("INVALID_ACTIVITY_CURSOR");
        }
        return jdbc.query("""
                SELECT activity.* FROM resolve.ticket_activities activity
                JOIN resolve.tickets ticket USING (tenant_id, ticket_id)
                WHERE activity.tenant_id = ? AND activity.ticket_id = ? AND ticket.assignee_principal_id = ?
                    AND activity.feed_sequence > ?
                ORDER BY activity.feed_sequence LIMIT 100
                """, TicketActivityService::readActivity,
                actor.tenantId(), ticketId, actor.principalId(), afterSequence);
    }

    private void authorize(SessionPrincipal actor) {
        if (!enabled || actor == null
                || (actor.role() != TenantRole.ASSET_OWNER && actor.role() != TenantRole.ADMINISTRATOR)) {
            throw unavailable();
        }
        memberships.verifyForUpdate(actor);
    }

    private static TicketActivity readActivity(ResultSet rs, int row) throws SQLException {
        return new TicketActivity(rs.getLong("feed_sequence"), rs.getObject("activity_id", UUID.class),
                rs.getObject("actor_principal_id", UUID.class), rs.getObject("recorded_at", OffsetDateTime.class).toInstant(),
                Kind.valueOf(rs.getString("activity_kind")), rs.getString("body_text"), rs.getString("filename"),
                rs.getObject("size_bytes", Long.class));
    }

    private static SecurityException unavailable() {
        LOG.debug("Ticket activity denied: RESOURCE_UNAVAILABLE");
        return new SecurityException("Resource unavailable");
    }
}
