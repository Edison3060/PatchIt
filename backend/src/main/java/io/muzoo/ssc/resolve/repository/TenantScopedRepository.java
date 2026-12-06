package io.muzoo.ssc.resolve.repository;

import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class TenantScopedRepository {
    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;

    public TenantScopedRepository(JdbcTemplate jdbc, ActiveMembership memberships) {
        this.jdbc = jdbc;
        this.memberships = memberships;
    }

    public record AssetRow(UUID assetId, UUID ownerPrincipalId, String displayLabel) {
    }

    public record TicketRow(UUID ticketId, UUID assetId, String state) {
    }

    public Optional<AssetRow> asset(SessionPrincipal principal, UUID assetId) {
        memberships.verify(principal);
        List<AssetRow> rows = jdbc.query("""
                SELECT asset_id, owner_principal_id, display_label FROM resolve.assets
                WHERE tenant_id = ? AND asset_id = ?
                """, (rs, index) -> new AssetRow(
                (UUID) rs.getObject("asset_id"), (UUID) rs.getObject("owner_principal_id"),
                rs.getString("display_label")), principal.tenantId(), assetId);
        return rows.stream().findFirst();
    }

    public Optional<TicketRow> ticket(SessionPrincipal principal, UUID ticketId) {
        memberships.verify(principal);
        List<TicketRow> rows = jdbc.query("""
                SELECT ticket_id, asset_id, state FROM resolve.tickets
                WHERE tenant_id = ? AND ticket_id = ?
                """, (rs, index) -> new TicketRow(
                (UUID) rs.getObject("ticket_id"), (UUID) rs.getObject("asset_id"),
                rs.getString("state")), principal.tenantId(), ticketId);
        return rows.stream().findFirst();
    }

    public int updateAssetLabelInternal(SessionPrincipal principal, UUID assetId, String label) {
        memberships.verify(principal);
        if (label == null || label.isBlank() || label.length() > 200) {
            throw new IllegalArgumentException("Invalid asset label");
        }
        if (principal.role() != TenantRole.ASSET_OWNER && principal.role() != TenantRole.ADMINISTRATOR) {
            throw new SecurityException("Resource unavailable");
        }
        return jdbc.update("""
                UPDATE resolve.assets SET display_label = ?
                WHERE tenant_id = ? AND asset_id = ? AND external_key IS NULL
                AND ((? AND owner_principal_id = ?) OR ?)
                """, label, principal.tenantId(), assetId,
                principal.role() == TenantRole.ASSET_OWNER, principal.principalId(),
                principal.role() == TenantRole.ADMINISTRATOR);
    }

    int startTicketInternal(SessionPrincipal principal, UUID ticketId) {
        memberships.verify(principal);
        if (principal.role() != TenantRole.ASSET_OWNER && principal.role() != TenantRole.ADMINISTRATOR) {
            throw new SecurityException("Resource unavailable");
        }
        return jdbc.update("""
                UPDATE resolve.tickets AS t SET state = 'IN_PROGRESS'
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND t.state = 'TRIAGE'
                AND t.assignee_principal_id IS NULL
                AND EXISTS (SELECT 1 FROM resolve.assets AS a
                   WHERE a.tenant_id = t.tenant_id AND a.asset_id = t.asset_id
                   AND ((? AND a.owner_principal_id = ?) OR ?))
                """, principal.tenantId(), ticketId,
                principal.role() == TenantRole.ASSET_OWNER, principal.principalId(),
                principal.role() == TenantRole.ADMINISTRATOR);
    }
}
