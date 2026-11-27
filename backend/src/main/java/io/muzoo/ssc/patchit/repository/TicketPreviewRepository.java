package io.muzoo.ssc.patchit.repository;

import io.muzoo.ssc.patchit.domain.Ticket.State;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class TicketPreviewRepository {
    private static final int BOARD_LIMIT = 100;
    private static final int TIMELINE_LIMIT = 100;
    private static final int SEARCH_PAGE = 25;
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;
    private final ActiveMembership memberships;

    public TicketPreviewRepository(JdbcTemplate jdbc, ActiveMembership memberships) {
        this.jdbc = jdbc;
        this.named = new NamedParameterJdbcTemplate(jdbc);
        this.memberships = memberships;
    }

    public record BoardTicket(UUID ticketId, UUID assetId, State state, long revision, boolean canStart,
                              boolean canViewDetails) {
    }

    public record BoardSnapshot(String contractVersion, List<BoardTicket> tickets, boolean truncated) {
    }

    public BoardSnapshot board(SessionPrincipal actor, boolean allowsAssignedWork) {
        var tickets = jdbc.query("""
                SELECT t.ticket_id, t.asset_id, t.state, t.revision,
                    COALESCE(? AND t.state = 'TRIAGE' AND t.assignee_principal_id = ?
                        AND t.revision < 9007199254740991 AND d.asset_id IS NULL, false) AS can_start,
                    COALESCE(? AND t.assignee_principal_id = ?, false) AS can_view_details
                FROM patchit.tickets t
                LEFT JOIN patchit.asset_retirements d USING (tenant_id, asset_id)
                WHERE t.tenant_id = ?
                ORDER BY t.ticket_id LIMIT ?
                """, (rs, row) -> boardTicket(rs),
                allowsAssignedWork, actor.principalId(), actor.role() == TenantRole.ADMINISTRATOR,
                actor.principalId(), actor.tenantId(), BOARD_LIMIT + 1);
        boolean truncated = tickets.size() > BOARD_LIMIT;
        return new BoardSnapshot("patchit-ticket-board/0",
                List.copyOf(tickets.subList(0, Math.min(tickets.size(), BOARD_LIMIT))), truncated);
    }

    public record SearchPage(String contractVersion, List<BoardTicket> tickets, long total, String nextCursor) {
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public SearchPage search(SessionPrincipal actor, boolean allowsAssignedWork, InventoryQuery query) {
        memberships.verify(actor);
        if (actor.role() != TenantRole.ADMINISTRATOR) throw new SecurityException("Ticket search unavailable");
        UUID tenant = actor.tenantId();
        UUID after = query.position("tickets", tenant);
        var params = AssetPreviewRepository.parameters(tenant, query, after)
                .addValue("limit", SEARCH_PAGE + 1).addValue("canWork", allowsAssignedWork)
                .addValue("actor", actor.principalId());
        String matches = """
                FROM patchit.tickets t
                JOIN patchit.assets a USING (tenant_id, asset_id)
                LEFT JOIN patchit.asset_retirements d USING (tenant_id, asset_id)
                WHERE t.tenant_id = :tenant AND (CAST(:state AS varchar) IS NULL OR t.state = :state)
                AND (strpos(t.ticket_id::text, :search) > 0 OR
                """ + AssetPreviewRepository.ASSET_TEXT_MATCH + ") AND " + AssetPreviewRepository.TEAM_MATCH;
        long total = named.queryForObject("SELECT count(*) " + matches, params, Long.class);
        if (after != null && !Boolean.TRUE.equals(named.queryForObject(
                "SELECT EXISTS (SELECT 1 " + matches + " AND t.ticket_id = :after)", params, Boolean.class))) {
            throw new InventoryQuery.StaleCursor();
        }
        String relation = query.order() == InventoryQuery.Order.ASC ? ">" : "<";
        var tickets = named.query("""
                SELECT t.ticket_id, t.asset_id, t.state, t.revision,
                    COALESCE(:canWork AND t.state = 'TRIAGE' AND t.assignee_principal_id = :actor
                        AND t.revision < 9007199254740991 AND d.asset_id IS NULL, false) AS can_start,
                    COALESCE(t.assignee_principal_id = :actor, false) AS can_view_details
                """ + matches + " AND (CAST(:after AS uuid) IS NULL OR t.ticket_id " + relation
                + " :after) ORDER BY t.ticket_id " + query.order() + " LIMIT :limit", params, (rs, row) -> boardTicket(rs));
        String next = tickets.size() > SEARCH_PAGE ? query.next("tickets", tenant,
                tickets.get(SEARCH_PAGE - 1).ticketId()) : null;
        return new SearchPage("patchit-ticket-search/0", AssetPreviewRepository.page(tickets, SEARCH_PAGE), total, next);
    }

    private static BoardTicket boardTicket(ResultSet rs) throws SQLException {
        return new BoardTicket(rs.getObject("ticket_id", UUID.class), rs.getObject("asset_id", UUID.class),
                State.valueOf(rs.getString("state")), rs.getLong("revision"),
                rs.getBoolean("can_start"), rs.getBoolean("can_view_details"));
    }

    public record TicketDetails(UUID ticketId, UUID assetId, String assetLabel, State state, long revision,
                                String sourceIssuer, UUID sourceFindingId, UUID sourceExportId,
                                String severity, String sourceDueAt) {
    }

    public record TimelineEvent(UUID eventId, String occurredAt, String kind, String fromState, String toState,
                                String noteText, String attachmentName, Long attachmentSizeBytes,
                                String verificationOutcome) {
    }

    public record DetailSnapshot(String contractVersion, TicketDetails ticket, List<TimelineEvent> events,
                                 UUID nextBefore) {
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Optional<DetailSnapshot> detail(SessionPrincipal actor, UUID ticketId, UUID before) {
        memberships.verify(actor);
        if (actor.role() != TenantRole.ADMINISTRATOR) {
            return Optional.empty();
        }
        UUID tenantId = actor.tenantId();
        var ticket = jdbc.query("""
                SELECT t.ticket_id, t.asset_id, a.display_label, t.state, t.revision, t.source_issuer,
                    t.source_finding_id, b.source_export_id, r.severity, r.due_at
                FROM patchit.tickets t
                JOIN patchit.assets a USING (tenant_id, asset_id)
                JOIN patchit.import_batches b USING (tenant_id, import_batch_id, source_issuer)
                LEFT JOIN patchit.source_import_records r
                  ON r.tenant_id = t.tenant_id AND r.import_batch_id = t.import_batch_id
                 AND r.source_issuer = t.source_issuer AND r.source_finding_id = t.source_finding_id
                 AND r.asset_ref = t.binding_asset_ref
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.assignee_principal_id = ?
                """, (rs, row) -> new TicketDetails(rs.getObject("ticket_id", UUID.class),
                rs.getObject("asset_id", UUID.class), rs.getString("display_label"),
                State.valueOf(rs.getString("state")), rs.getLong("revision"), rs.getString("source_issuer"),
                rs.getObject("source_finding_id", UUID.class), rs.getObject("source_export_id", UUID.class),
                rs.getString("severity"), utc(rs, "due_at")), tenantId, ticketId, actor.principalId())
                .stream().findFirst();
        if (ticket.isEmpty()) {
            return Optional.empty();
        }
        if (before != null && !Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM patchit.audit_events
                    WHERE tenant_id = ? AND ticket_id = ? AND event_id = ?)
                """, Boolean.class, tenantId, ticketId, before))) {
            return Optional.empty();
        }
        var events = jdbc.query("""
                SELECT e.event_id, e.occurred_at, e.from_state, e.to_state,
                    CASE WHEN v.verification_id IS NOT NULL THEN 'INDEPENDENT_VERIFICATION'
                         WHEN r.request_id IS NOT NULL THEN 'RETEST_REQUESTED'
                         WHEN w.activity_kind IS NOT NULL THEN w.activity_kind
                         ELSE e.event_type END AS kind,
                    w.body_text, w.filename, w.size_bytes, v.outcome
                FROM patchit.audit_events e
                LEFT JOIN patchit.ticket_activities w
                  ON w.tenant_id = e.tenant_id AND w.ticket_id = e.ticket_id AND w.activity_id = e.event_id
                LEFT JOIN patchit.retest_requests r
                  ON r.tenant_id = e.tenant_id AND r.ticket_id = e.ticket_id
                 AND r.request_id = e.request_id AND r.ticket_revision = e.revision_after
                LEFT JOIN patchit.verifications v
                  ON v.tenant_id = e.tenant_id AND v.ticket_id = e.ticket_id
                 AND v.verification_id = e.request_id AND v.ticket_revision = e.revision_after
                WHERE e.tenant_id = ? AND e.ticket_id = ?
                  AND (CAST(? AS uuid) IS NULL OR (e.occurred_at, e.event_id) < (
                      SELECT occurred_at, event_id FROM patchit.audit_events
                      WHERE tenant_id = ? AND ticket_id = ? AND event_id = ?))
                ORDER BY e.occurred_at DESC, e.event_id DESC LIMIT ?
                """, (rs, row) -> new TimelineEvent(rs.getObject("event_id", UUID.class), utc(rs, "occurred_at"),
                rs.getString("kind"), rs.getString("from_state"), rs.getString("to_state"), rs.getString("body_text"),
                rs.getString("filename"), rs.getObject("size_bytes", Long.class), rs.getString("outcome")),
                tenantId, ticketId, before, tenantId, ticketId, before, TIMELINE_LIMIT + 1);
        UUID next = events.size() > TIMELINE_LIMIT ? events.get(TIMELINE_LIMIT - 1).eventId() : null;
        return Optional.of(new DetailSnapshot("patchit-ticket-detail/0", ticket.get(),
                List.copyOf(events.subList(0, Math.min(events.size(), TIMELINE_LIMIT))), next));
    }

    private static String utc(ResultSet rs, String field) throws SQLException {
        var time = rs.getObject(field, OffsetDateTime.class);
        return time == null ? null : time.toInstant().toString();
    }
}
