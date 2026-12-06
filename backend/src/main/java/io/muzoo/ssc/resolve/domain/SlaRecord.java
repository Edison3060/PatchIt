package io.muzoo.ssc.resolve.domain;

import java.time.Instant;
import java.util.UUID;

public record SlaRecord(UUID tenantId, UUID ticketId, UUID importBatchId, String sourceIssuer,
        UUID sourceFindingId, String assetRef, Instant dueAt, String policyVersion,
        Instant sourceEventAt, Instant importedAt) {
}
