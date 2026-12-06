package io.muzoo.ssc.resolve.service;

import io.muzoo.ssc.resolve.domain.AssetRetirement;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetLifecycleService {
    private final JdbcTemplate jdbc;
    private final AssetIdentityService assets;

    public AssetLifecycleService(JdbcTemplate jdbc, AssetIdentityService assets) {
        this.jdbc = jdbc;
        this.assets = assets;
    }

    @Transactional
    public AssetRetirement retire(SessionPrincipal actor, UUID assetId, String reason) {
        assets.requireAdministrator(actor);
        AssetRetirement.validateReason(reason);
        assets.lockEnrolledAsset(actor, assetId);
        jdbc.update("""
                INSERT INTO resolve.asset_retirements (tenant_id, asset_id, retired_by, reason)
                VALUES (?, ?, ?, ?) ON CONFLICT (tenant_id, asset_id) DO NOTHING
                """, actor.tenantId(), assetId, actor.principalId(), reason);
        var event = readRetirement(actor, assetId)
                .orElseThrow(() -> new IllegalStateException("Asset retirement was not saved"));
        if (!event.reason().equals(reason)) {
            throw new IllegalStateException("Conflicting retirement reason requires review");
        }
        return event;
    }

    @Transactional(readOnly = true)
    public Optional<AssetRetirement> retirement(SessionPrincipal actor, UUID assetId) {
        assets.requireReadAdministrator(actor);
        return readRetirement(actor, Objects.requireNonNull(assetId));
    }

    private Optional<AssetRetirement> readRetirement(SessionPrincipal actor, UUID assetId) {
        var rows = jdbc.query("""
                SELECT retired_by, retired_at, reason FROM resolve.asset_retirements
                WHERE tenant_id = ? AND asset_id = ?
                """, (rs, row) -> new AssetRetirement(AssetRetirement.VERSION, actor.tenantId(), assetId,
                AssetRetirement.RETIRED, rs.getObject("retired_by", UUID.class),
                rs.getTimestamp("retired_at").toInstant(), rs.getString("reason")), actor.tenantId(), assetId);
        return rows.stream().findFirst();
    }
}
