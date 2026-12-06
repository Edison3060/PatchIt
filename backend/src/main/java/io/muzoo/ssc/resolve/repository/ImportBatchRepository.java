package io.muzoo.ssc.resolve.repository;

import io.muzoo.ssc.resolve.ingest.TaskParser;
import java.util.Optional;
import java.util.UUID;

public interface ImportBatchRepository {
    record StoredBatch(UUID importBatchId, String payloadSha256, String rawPayload, int recordCount, long persistedRecordCount) {
    }

    boolean reserveBatch(TaskParser.ParsedBatch batch, UUID importBatchId);

    void writePayload(TaskParser.ParsedBatch batch, UUID importBatchId);

    void writeCandidate(TaskParser.ParsedBatch batch, UUID importBatchId, TaskParser.SourceTask task);

    Optional<StoredBatch> find(UUID tenantId, String sourceIssuer, UUID exportId);
}
