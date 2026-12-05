package io.muzoo.ssc.patchit.repository;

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
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AssetPreviewRepository {
    private static final int PAGE = 25;
    private static final int DETAIL_LIMIT = 50;
    static final String ASSET_TEXT_MATCH = """
            (:search = '' OR strpos(lower(a.display_label), :search) > 0
                OR strpos(a.asset_id::text, :search) > 0
                OR strpos(lower(a.external_key), :search) > 0
                OR EXISTS (SELECT 1 FROM patchit.asset_aliases x
                    WHERE x.tenant_id = a.tenant_id AND x.asset_id = a.asset_id
                      AND strpos(x.alias, :search) > 0))
            """;
    static final String TEAM_MATCH = """
            (CAST(:team AS uuid) IS NULL OR a.owner_team_id = :team)
            """;
    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate named;
    private final ActiveMembership memberships;

    public AssetPreviewRepository(JdbcTemplate jdbc, ActiveMembership memberships) {
        this.jdbc = jdbc;
        this.named = new NamedParameterJdbcTemplate(jdbc);
        this.memberships = memberships;
    }

    public record AssetRow(UUID assetId, String displayLabel, UUID ownerPrincipalId, UUID ownerTeamId,
                           String status, boolean retired) {
    }

    public record AssetPage(String contractVersion, List<AssetRow> assets, long total, String nextCursor) {
    }

    public record Finding(UUID ticketId, String sourceIssuer, UUID sourceFindingId, String state, boolean reopened) {
    }

    public record HistoryEvent(String kind, String occurredAt, UUID teamId) {
    }

    public record AssetDetail(String contractVersion, AssetRow asset, String externalKey, List<String> aliases,
                              List<Finding> findings, List<HistoryEvent> history, boolean moreAliases,
                              boolean moreFindings, boolean moreHistory) {
    }

    private record Identity(AssetRow asset, String externalKey) {
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AssetPage inventory(SessionPrincipal actor, InventoryQuery query) {
        requireAdministrator(actor);
        UUID after = query.position("assets", actor.tenantId());
        var params = parameters(actor.tenantId(), query, after).addValue("limit", PAGE + 1);
        String matches = """
                FROM patchit.assets a WHERE a.tenant_id = :tenant AND
                """ + ASSET_TEXT_MATCH + " AND " + TEAM_MATCH + """
                AND (CAST(:state AS varchar) IS NULL OR EXISTS (
                    SELECT 1 FROM patchit.tickets t WHERE t.tenant_id = a.tenant_id
                    AND t.asset_id = a.asset_id AND t.state = :state))
                """;
        long total = named.queryForObject("SELECT count(*) " + matches, params, Long.class);
        if (after != null && !Boolean.TRUE.equals(named.queryForObject(
                "SELECT EXISTS (SELECT 1 " + matches + " AND a.asset_id = :after)", params, Boolean.class))) {
            throw new InventoryQuery.StaleCursor();
        }
        String relation = query.order() == InventoryQuery.Order.ASC ? ">" : "<";
        var rows = named.query("""
                SELECT a.asset_id, a.display_label, a.owner_principal_id, a.owner_team_id, a.asset_status,
                    EXISTS (SELECT 1 FROM patchit.asset_retirements r
                    WHERE r.tenant_id = a.tenant_id AND r.asset_id = a.asset_id) AS retired
                """ + matches + " AND (CAST(:after AS uuid) IS NULL OR a.asset_id " + relation
                + " :after) ORDER BY a.asset_id " + query.order() + " LIMIT :limit", params, (rs, i) -> asset(rs));
        String next = rows.size() > PAGE ? query.next("assets", actor.tenantId(), rows.get(PAGE - 1).assetId()) : null;
        return new AssetPage("patchit-asset-inventory/0", page(rows, PAGE), total, next);
    }

    static MapSqlParameterSource parameters(UUID tenant, InventoryQuery query, UUID after) {
        return new MapSqlParameterSource("tenant", tenant).addValue("search", query.search())
                .addValue("team", query.team()).addValue("state", query.state() == null ? null : query.state().name())
                .addValue("after", after);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Optional<AssetDetail> detail(SessionPrincipal actor, UUID assetId) {
        requireAdministrator(actor);
        UUID tenant = actor.tenantId();
        var identity = jdbc.query("""
                SELECT a.asset_id, a.display_label, a.owner_principal_id, a.owner_team_id, a.asset_status,
                    a.external_key, (r.asset_id IS NOT NULL) AS retired FROM patchit.assets a
                LEFT JOIN patchit.asset_retirements r USING (tenant_id, asset_id)
                WHERE a.tenant_id = ? AND a.asset_id = ?
                """, (rs, i) -> new Identity(asset(rs), rs.getString("external_key")), tenant, assetId)
                .stream().findFirst();
        if (identity.isEmpty()) return Optional.empty();
        var aliases = jdbc.queryForList("""
                SELECT alias FROM patchit.asset_aliases WHERE tenant_id = ? AND asset_id = ? ORDER BY alias LIMIT ?
                """, String.class, tenant, assetId, DETAIL_LIMIT + 1);
        var findings = jdbc.query("""
                SELECT t.ticket_id, t.source_issuer, t.source_finding_id, t.state,
                    EXISTS (SELECT 1 FROM patchit.ticket_recurrences r
                        WHERE r.tenant_id = t.tenant_id AND r.ticket_id = t.ticket_id) AS reopened
                FROM patchit.tickets t
                WHERE t.tenant_id = ? AND t.asset_id = ?
                ORDER BY (t.state IN ('RESOLVED', 'RISK_ACCEPTED')), t.ticket_id LIMIT ?
                """, (rs, i) -> new Finding(rs.getObject("ticket_id", UUID.class), rs.getString("source_issuer"),
                rs.getObject("source_finding_id", UUID.class), rs.getString("state"), rs.getBoolean("reopened")),
                tenant, assetId, DETAIL_LIMIT + 1);
        var history = jdbc.query("""
                SELECT kind, occurred_at, team_id FROM (
                    SELECT event_type AS kind, occurred_at, NULL::uuid AS team_id, event_id
                    FROM patchit.asset_identity_events WHERE tenant_id = ? AND asset_id = ?
                    UNION ALL
                    SELECT 'OWNERSHIP_CHANGED', occurred_at, new_team_id, event_id
                    FROM patchit.asset_ownership_events WHERE tenant_id = ? AND asset_id = ?
                    UNION ALL
                    SELECT 'RETIRED', retired_at, NULL::uuid, asset_id
                    FROM patchit.asset_retirements WHERE tenant_id = ? AND asset_id = ?
                ) events ORDER BY occurred_at DESC, kind, event_id DESC LIMIT ?
                """, (rs, i) -> new HistoryEvent(rs.getString("kind"),
                rs.getObject("occurred_at", OffsetDateTime.class).toInstant().toString(),
                rs.getObject("team_id", UUID.class)), tenant, assetId, tenant, assetId, tenant, assetId, DETAIL_LIMIT + 1);
        return identity.map(row -> new AssetDetail("patchit-asset-detail/0", row.asset(), row.externalKey(),
                page(aliases, DETAIL_LIMIT), page(findings, DETAIL_LIMIT), page(history, DETAIL_LIMIT),
                aliases.size() > DETAIL_LIMIT, findings.size() > DETAIL_LIMIT, history.size() > DETAIL_LIMIT));
    }

    private void requireAdministrator(SessionPrincipal actor) {
        memberships.verify(actor);
        if (actor.role() != TenantRole.ADMINISTRATOR) throw new SecurityException("Asset inventory unavailable");
    }

    private static AssetRow asset(ResultSet rs) throws SQLException {
        return new AssetRow(rs.getObject("asset_id", UUID.class), rs.getString("display_label"),
                rs.getObject("owner_principal_id", UUID.class), rs.getObject("owner_team_id", UUID.class),
                rs.getString("asset_status"), rs.getBoolean("retired"));
    }

    static <T> List<T> page(List<T> rows, int size) {
        return List.copyOf(rows.subList(0, Math.min(size, rows.size())));
    }
}
