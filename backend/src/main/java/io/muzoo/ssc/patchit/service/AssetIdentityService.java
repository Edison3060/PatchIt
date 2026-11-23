package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.domain.Asset;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetIdentityService {
    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;
    private final boolean enabled;

    public AssetIdentityService(JdbcTemplate jdbc, ActiveMembership memberships,
            @Value("${patchit.asset-management.internal-enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.memberships = memberships;
        this.enabled = enabled;
    }

    @Transactional
    public Asset create(SessionPrincipal actor, String key, String label, String environment) {
        requireAdministrator(actor);
        Asset.validateEnrollment(key, label, environment);
        UUID assetId = UUID.randomUUID();
        int inserted = jdbc.update("""
                INSERT INTO patchit.assets (tenant_id, asset_id, owner_principal_id,
                    external_key, display_label, environment)
                VALUES (?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING
                """, actor.tenantId(), assetId, actor.principalId(), key, label, environment);
        if (inserted != 1) {
            throw new IllegalArgumentException("Asset key is unavailable");
        }
        audit(actor, assetId, "CREATED");
        return snapshot(actor, assetId);
    }

    @Transactional
    public Asset addAlias(SessionPrincipal actor, UUID assetId, String alias) {
        requireAdministrator(actor);
        Asset.validateAlias(alias);
        lockEnrolledAsset(actor, assetId);
        int inserted = jdbc.update("""
                INSERT INTO patchit.asset_aliases (tenant_id, asset_id, alias)
                VALUES (?, ?, ?) ON CONFLICT (tenant_id, alias) DO NOTHING
                """, actor.tenantId(), assetId, alias);
        if (inserted != 1) {
            throw new IllegalArgumentException("Asset alias is unavailable");
        }
        jdbc.update("""
                UPDATE patchit.assets SET updated_at = statement_timestamp()
                WHERE tenant_id = ? AND asset_id = ?
                """, actor.tenantId(), assetId);
        audit(actor, assetId, "ALIAS_ADDED");
        return snapshot(actor, assetId);
    }

    @Transactional
    public Asset rename(SessionPrincipal actor, UUID assetId, String label) {
        requireAdministrator(actor);
        Asset.validateLabel(label);
        lockEnrolledAsset(actor, assetId);
        int changed = jdbc.update("""
                UPDATE patchit.assets SET display_label = ?
                WHERE tenant_id = ? AND asset_id = ? AND display_label IS DISTINCT FROM ?
                """, label, actor.tenantId(), assetId, label);
        if (changed == 1) {
            audit(actor, assetId, "RENAMED");
        }
        return snapshot(actor, assetId);
    }

    @Transactional(readOnly = true)
    public Asset get(SessionPrincipal actor, UUID assetId) {
        requireReadAdministrator(actor);
        return snapshot(actor, assetId);
    }

    private void requireEnabledAdministrator(SessionPrincipal actor) {
        if (!enabled || actor == null || actor.role() != TenantRole.ADMINISTRATOR) {
            throw new SecurityException("Resource unavailable");
        }
    }

    void requireReadAdministrator(SessionPrincipal actor) {
        requireEnabledAdministrator(actor);
        memberships.verify(actor);
    }

    void requireAdministrator(SessionPrincipal actor) {
        requireEnabledAdministrator(actor);
        memberships.verifyForUpdate(actor);
    }

    private void lockEnrolledAsset(SessionPrincipal actor, UUID assetId) {
        var ids = jdbc.query("""
                SELECT asset_id FROM patchit.assets
                WHERE tenant_id = ? AND asset_id = ? AND external_key IS NOT NULL FOR UPDATE
                """, (rs, index) -> rs.getObject("asset_id", UUID.class),
                actor.tenantId(), Objects.requireNonNull(assetId));
        if (ids.isEmpty()) {
            throw new SecurityException("Resource unavailable");
        }
    }

    private Asset snapshot(SessionPrincipal actor, UUID assetId) {
        var rows = jdbc.query("""
                SELECT a.external_key, a.display_label, a.environment, a.created_at, a.updated_at,
                    ARRAY(SELECT alias FROM patchit.asset_aliases AS al
                        WHERE al.tenant_id = a.tenant_id AND al.asset_id = a.asset_id
                        ORDER BY alias) AS aliases
                FROM patchit.assets AS a
                WHERE a.tenant_id = ? AND a.asset_id = ? AND a.external_key IS NOT NULL
                """, (rs, index) -> new Asset(actor.tenantId(), assetId, rs.getString("external_key"),
                rs.getString("display_label"), rs.getString("environment"),
                java.util.List.of((String[]) rs.getArray("aliases").getArray()),
                rs.getTimestamp("created_at").toInstant(), rs.getTimestamp("updated_at").toInstant()),
                actor.tenantId(), Objects.requireNonNull(assetId));
        return rows.stream().findFirst().orElseThrow(() -> new SecurityException("Resource unavailable"));
    }

    private void audit(SessionPrincipal actor, UUID assetId, String event) {
        int written = jdbc.update("""
                INSERT INTO patchit.asset_identity_events
                    (tenant_id, event_id, asset_id, actor_principal_id, event_type)
                VALUES (?, ?, ?, ?, ?)
                """, actor.tenantId(), UUID.randomUUID(), assetId, actor.principalId(), event);
        if (written != 1) {
            throw new IllegalStateException("Asset identity audit failed");
        }
    }
}
