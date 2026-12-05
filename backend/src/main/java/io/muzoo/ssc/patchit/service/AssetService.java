package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.domain.AssetOwnership;
import io.muzoo.ssc.patchit.domain.AssetOwnership.Classification;
import io.muzoo.ssc.patchit.domain.AssetOwnership.Status;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetService {
    private final JdbcTemplate jdbc;
    private final AssetIdentityService access;

    public AssetService(JdbcTemplate jdbc, AssetIdentityService access) {
        this.jdbc = jdbc;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public Optional<AssetOwnership> getOwnership(SessionPrincipal actor, UUID assetId) {
        access.requireReadAdministrator(actor);
        return readOwnership(actor, assetId, false);
    }

    @Transactional
    public AssetOwnership transferOwnership(SessionPrincipal actor, UUID assetId, UUID destinationTeam,
            Classification classification, Status status) {
        access.requireAdministrator(actor);
        var next = new AssetOwnership(actor.tenantId(), assetId, destinationTeam, classification, status);
        var previous = readOwnership(actor, assetId, true).orElse(null);
        if (next.equals(previous)) {
            return next;
        }

        var teams = jdbc.query("""
                SELECT team_id FROM patchit.asset_owner_teams
                WHERE tenant_id = ? AND team_id = ? FOR KEY SHARE
                """, (rs, index) -> rs.getObject("team_id", UUID.class), actor.tenantId(), destinationTeam);
        if (teams.isEmpty()) {
            throw new SecurityException("Resource unavailable");
        }

        int changed = jdbc.update("""
                UPDATE patchit.assets SET owner_team_id = ?, classification = ?, asset_status = ?
                WHERE tenant_id = ? AND asset_id = ?
                """, destinationTeam, classification.name(), status.name(), actor.tenantId(), assetId);
        if (changed != 1) {
            throw new IllegalStateException("Asset ownership update failed");
        }
        auditTransfer(actor, previous, next);
        return next;
    }

    private Optional<AssetOwnership> readOwnership(SessionPrincipal actor, UUID assetId, boolean lock) {
        String query = """
                SELECT owner_team_id, classification, asset_status FROM patchit.assets
                WHERE tenant_id = ? AND asset_id = ? AND external_key IS NOT NULL
                """;
        var rows = jdbc.query(lock ? query + " FOR UPDATE" : query, (rs, index) -> {
            UUID team = rs.getObject("owner_team_id", UUID.class);
            if (team == null) {
                return Optional.<AssetOwnership>empty();
            }
            return Optional.of(new AssetOwnership(actor.tenantId(), assetId, team,
                    Classification.valueOf(rs.getString("classification")),
                    Status.valueOf(rs.getString("asset_status"))));
        }, actor.tenantId(), Objects.requireNonNull(assetId));
        return rows.stream().findFirst().orElseThrow(() -> new SecurityException("Resource unavailable"));
    }

    private void auditTransfer(SessionPrincipal actor, AssetOwnership previous, AssetOwnership next) {
        int written = jdbc.update("""
                INSERT INTO patchit.asset_ownership_events (
                    tenant_id, event_id, asset_id, actor_principal_id, previous_team_id,
                    previous_classification, previous_status, new_team_id, new_classification, new_status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, actor.tenantId(), UUID.randomUUID(), next.assetId(), actor.principalId(),
                previous == null ? null : previous.ownerTeamId(),
                previous == null ? null : previous.classification().name(),
                previous == null ? null : previous.status().name(),
                next.ownerTeamId(), next.classification().name(), next.status().name());
        if (written != 1) {
            throw new IllegalStateException("Asset ownership audit failed");
        }
    }
}
