package io.muzoo.ssc.patchit.domain;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public record AssetFindingLink(String contractVersion, UUID tenantId, UUID assetId, UUID importBatchId,
        String sourceIssuer, UUID exportId, UUID sourceFindingId, String assetRef, List<UUID> sourceLogIds,
        String recordSha256, UUID reviewedBy, Instant reviewedAt) {
    public static final String VERSION = "patchit-asset-finding/0";
    private static final Pattern ASSET_REF = Pattern.compile("[A-Za-z0-9._:-]{1,120}");

    public AssetFindingLink {
        sourceLogIds = List.copyOf(sourceLogIds);
    }

    public record SourceRevision(UUID importBatchId, UUID sourceFindingId, String assetRef) {
        public SourceRevision {
            Objects.requireNonNull(importBatchId);
            Objects.requireNonNull(sourceFindingId);
            if (assetRef == null || !ASSET_REF.matcher(assetRef).matches()) {
                throw new IllegalArgumentException("Invalid source reference");
            }
        }
    }
}
