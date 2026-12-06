package io.muzoo.ssc.resolve.domain;

import java.util.Objects;
import java.util.UUID;

public record AssetOwnership(UUID tenantId, UUID assetId, UUID ownerTeamId,
        Classification classification, Status status) {
    public AssetOwnership {
        Objects.requireNonNull(tenantId);
        Objects.requireNonNull(assetId);
        Objects.requireNonNull(ownerTeamId);
        Objects.requireNonNull(classification);
        Objects.requireNonNull(status);
    }

    public enum Classification { INTERNAL, RESTRICTED }
    public enum Status { ACTIVE, INACTIVE }
}
