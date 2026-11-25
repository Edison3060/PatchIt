package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.ingest.TaskParser;
import io.muzoo.ssc.patchit.repository.ImportBatchRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TaskImportService {
    private static final Logger LOGGER = LoggerFactory.getLogger(TaskImportService.class);
    public static final String RESULT_VERSION = "patchit-import-journal/0";
    private final ImportBatchRepository repository;
    private final TaskParser parser = new TaskParser();
    private final boolean internalEnabled;

    public TaskImportService(ImportBatchRepository repository,
            @Value("${patchit.import.internal-enabled:false}") boolean internalEnabled) {
        this.repository = repository;
        this.internalEnabled = internalEnabled;
    }

    public record ImportResult(String contractVersion, UUID tenantId, String sourceIssuer,
            UUID exportId, UUID importBatchId, String status, int stagedRecordCount, boolean replayed) {
    }

    @Transactional
    public ImportResult importValidatedInternal(UUID authorizedTenantId, String trustedIssuer, String rawJson) {
        if (!internalEnabled) {
            throw new SecurityException("Source import is disabled");
        }
        TaskParser.ParsedBatch batch;
        try {
            batch = parser.parse(rawJson, authorizedTenantId, trustedIssuer);
        } catch (IllegalArgumentException invalid) {
            LOGGER.debug("IMPORT_VALIDATION_REJECTED: check schema version and required field formats");
            throw invalid;
        }
        UUID candidateBatchId = UUID.randomUUID();
        if (repository.reserveBatch(batch, candidateBatchId)) {
            repository.writePayload(batch, candidateBatchId);
            for (TaskParser.SourceTask task : batch.tasks()) {
                repository.writeCandidate(batch, candidateBatchId, task);
            }
            return new ImportResult(RESULT_VERSION, batch.tenantId(), batch.sourceIssuer(),
                    batch.exportId(), candidateBatchId, "PENDING_ASSET_REVIEW", batch.tasks().size(), false);
        }
        ImportBatchRepository.StoredBatch previous = repository.find(
                batch.tenantId(), batch.sourceIssuer(), batch.exportId())
                .orElseThrow(() -> new IllegalStateException("Incomplete import journal requires review"));
        if (!batch.payloadSha256().equals(previous.payloadSha256())
                || !batch.rawPayload().equals(previous.rawPayload())
                || batch.tasks().size() != previous.recordCount()
                || previous.persistedRecordCount() != previous.recordCount()) {
            throw new IllegalStateException("Conflicting source export requires review");
        }
        return new ImportResult(RESULT_VERSION, batch.tenantId(), batch.sourceIssuer(),
                batch.exportId(), previous.importBatchId(), "PENDING_ASSET_REVIEW", previous.recordCount(), true);
    }
}
