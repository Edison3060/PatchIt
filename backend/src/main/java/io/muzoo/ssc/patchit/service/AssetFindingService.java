package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.domain.AssetFindingLink;
import io.muzoo.ssc.patchit.domain.AssetFindingLink.SourceRevision;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.util.Arrays;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AssetFindingService {
    private final JdbcTemplate jdbc;
    private final AssetIdentityService assets;

    public AssetFindingService(JdbcTemplate jdbc, AssetIdentityService assets) {
        this.jdbc = jdbc;
        this.assets = assets;
    }

    @Transactional
    public AssetFindingLink associate(SessionPrincipal actor, UUID assetId, SourceRevision source) {
        assets.requireAdministrator(actor);
        Objects.requireNonNull(source);
        assets.lockEnrolledAsset(actor, assetId);
        jdbc.update("""
                INSERT INTO patchit.asset_finding_links
                    (tenant_id, asset_id, import_batch_id, source_finding_id, asset_ref, reviewed_by)
                SELECT r.tenant_id, ?, r.import_batch_id, r.source_finding_id, r.asset_ref, ?
                FROM patchit.source_import_records r
                WHERE r.tenant_id = ? AND r.import_batch_id = ? AND r.source_finding_id = ? AND r.asset_ref = ?
                    AND NOT EXISTS (SELECT 1 FROM patchit.asset_retirements d
                                    WHERE d.tenant_id = r.tenant_id AND d.asset_id = ?)
                ON CONFLICT (tenant_id, asset_id, import_batch_id, source_finding_id) DO NOTHING
                """, assetId, actor.principalId(), actor.tenantId(), source.importBatchId(),
                source.sourceFindingId(), source.assetRef(), assetId);
        var rows = jdbc.query("""
                SELECT r.source_issuer, p.source_export_id, r.asset_ref, r.record_sha256,
                       ARRAY(SELECT entry FROM jsonb_array_elements_text(r.source_log_ids)
                             WITH ORDINALITY AS log(entry, position) ORDER BY position) AS source_log_ids,
                       l.reviewed_by, l.reviewed_at
                FROM patchit.asset_finding_links l
                JOIN patchit.source_import_records r USING (tenant_id, import_batch_id, source_finding_id, asset_ref)
                JOIN patchit.source_import_payloads p USING (tenant_id, import_batch_id, source_issuer)
                WHERE l.tenant_id = ? AND l.asset_id = ? AND l.import_batch_id = ? AND l.source_finding_id = ?
                """, (rs, row) -> new AssetFindingLink(AssetFindingLink.VERSION, actor.tenantId(), assetId,
                source.importBatchId(), rs.getString("source_issuer"), rs.getObject("source_export_id", UUID.class),
                source.sourceFindingId(), rs.getString("asset_ref"),
                Arrays.stream((String[]) rs.getArray("source_log_ids").getArray()).map(UUID::fromString).toList(),
                rs.getString("record_sha256"), rs.getObject("reviewed_by", UUID.class),
                rs.getTimestamp("reviewed_at").toInstant()), actor.tenantId(), assetId,
                source.importBatchId(), source.sourceFindingId());
        var result = rows.stream().findFirst().orElseThrow(() -> new SecurityException("Resource unavailable"));
        if (!result.assetRef().equals(source.assetRef())) {
            throw new IllegalStateException("Conflicting source association requires review");
        }
        return result;
    }
}
