package io.muzoo.ssc.patchit.repository;

import io.muzoo.ssc.patchit.domain.Ticket.State;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TicketPreviewRepository {
    private static final int BOARD_LIMIT = 100;
    private final JdbcTemplate jdbc;

    public TicketPreviewRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record BoardTicket(UUID ticketId, UUID assetId, State state, long revision, boolean canStart) {
    }

    public record BoardSnapshot(String contractVersion, List<BoardTicket> tickets, boolean truncated) {
    }

    public BoardSnapshot board(SessionPrincipal actor, boolean allowsAssignedWork) {
        var tickets = jdbc.query("""
                SELECT t.ticket_id, t.asset_id, t.state, t.revision,
                    COALESCE(? AND t.state = 'TRIAGE' AND t.assignee_principal_id = ?
                        AND t.revision < 9007199254740991 AND d.asset_id IS NULL, false) AS can_start
                FROM patchit.tickets t
                LEFT JOIN patchit.asset_retirements d USING (tenant_id, asset_id)
                WHERE t.tenant_id = ?
                ORDER BY t.ticket_id LIMIT ?
                """, (rs, row) -> new BoardTicket(rs.getObject("ticket_id", UUID.class),
                rs.getObject("asset_id", UUID.class), State.valueOf(rs.getString("state")),
                rs.getLong("revision"), rs.getBoolean("can_start")),
                allowsAssignedWork, actor.principalId(), actor.tenantId(), BOARD_LIMIT + 1);
        boolean truncated = tickets.size() > BOARD_LIMIT;
        return new BoardSnapshot("patchit-ticket-board/0",
                List.copyOf(tickets.subList(0, Math.min(tickets.size(), BOARD_LIMIT))), truncated);
    }
}
