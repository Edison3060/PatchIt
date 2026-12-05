package io.muzoo.ssc.patchit.repository;

import io.muzoo.ssc.patchit.ingest.TaskParser;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcImportBatchRepository implements ImportBatchRepository {
    private final JdbcTemplate jdbc;

    public JdbcImportBatchRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public boolean reserveBatch(TaskParser.ParsedBatch batch, UUID importBatchId) {
        int inserted = jdbc.update("""
                INSERT INTO patchit.import_batches
                    (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version)
                VALUES (?, ?, ?, ?, ?)
                ON CONFLICT (tenant_id, source_issuer, source_export_id) DO NOTHING
                """, batch.tenantId(), importBatchId, batch.sourceIssuer(), batch.exportId(), batch.schemaVersion());
        if (inserted != 0 && inserted != 1) {
            throw new IllegalStateException("Unexpected source batch insert result");
        }
        return inserted == 1;
    }

    @Override
    public void writePayload(TaskParser.ParsedBatch batch, UUID importBatchId) {
        int inserted = jdbc.update("""
                INSERT INTO patchit.source_import_payloads
                    (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version,
                     payload_sha256, raw_payload, record_count, status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'PENDING_ASSET_REVIEW')
                """, batch.tenantId(), importBatchId, batch.sourceIssuer(), batch.exportId(), batch.schemaVersion(),
                batch.payloadSha256(), batch.rawPayload(), batch.tasks().size());
        if (inserted != 1) {
            throw new IllegalStateException("Import payload write failed");
        }
    }

    @Override
    public void writeCandidate(TaskParser.ParsedBatch batch, UUID importBatchId, TaskParser.SourceTask task) {
        String logIds = task.sourceLogIds().stream().map(id -> "\"" + id + "\"")
                .collect(Collectors.joining(",", "[", "]"));
        int inserted = jdbc.update("""
                INSERT INTO patchit.source_import_records
                    (tenant_id, import_batch_id, source_issuer, source_finding_id, asset_ref,
                     source_log_ids, record_sha256, cvss_vector, cvss_score, severity, due_at,
                     source_policy_version, source_event_at)
                VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?, ?, ?)
                """, batch.tenantId(), importBatchId, batch.sourceIssuer(), task.sourceFindingId(), task.assetRef(),
                logIds, task.recordSha256(), task.cvssVector(), task.cvssScore(), task.severity(),
                timestamp(task.dueAt()), task.policyVersion(), timestamp(task.sourceEventAt()));
        if (inserted != 1) {
            throw new IllegalStateException("Import candidate write failed");
        }
    }

    private static Timestamp timestamp(String value) {
        return value == null ? null : Timestamp.from(Instant.parse(value));
    }

    @Override
    public Optional<StoredBatch> find(UUID tenantId, String sourceIssuer, UUID exportId) {
        List<StoredBatch> rows = jdbc.query("""
                SELECT p.import_batch_id, p.payload_sha256, p.raw_payload, p.record_count,
                       (SELECT count(*) FROM patchit.source_import_records r
                        WHERE r.tenant_id = p.tenant_id AND r.import_batch_id = p.import_batch_id
                          AND r.source_issuer = p.source_issuer) AS persisted_count
                FROM patchit.source_import_payloads p
                JOIN patchit.import_batches b
                  ON b.tenant_id = p.tenant_id AND b.import_batch_id = p.import_batch_id
                 AND b.source_issuer = p.source_issuer AND b.source_export_id = p.source_export_id
                 AND b.source_schema_version = p.source_schema_version
                WHERE p.tenant_id = ? AND p.source_issuer = ? AND p.source_export_id = ?
                """, (rs, row) -> new StoredBatch(
                rs.getObject("import_batch_id", UUID.class), rs.getString("payload_sha256"),
                rs.getString("raw_payload"), rs.getInt("record_count"),
                rs.getLong("persisted_count")), tenantId, sourceIssuer, exportId);
        if (rows.size() > 1) {
            throw new IllegalStateException("Ambiguous source import journal");
        }
        return rows.stream().findFirst();
    }
}
