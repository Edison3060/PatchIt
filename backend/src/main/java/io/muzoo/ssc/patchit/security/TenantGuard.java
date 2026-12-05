package io.muzoo.ssc.patchit.security;

import java.util.Objects;
import java.util.UUID;

public final class TenantGuard {
    private TenantGuard() {
    }

    public record Actor(UUID principalId, UUID tenantId, TenantRole role) {
        public Actor {
            Objects.requireNonNull(principalId);
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(role);
        }
    }

    public static void requireTenant(Actor actor, UUID rowTenantId) {
        Objects.requireNonNull(actor);
        if (!actor.tenantId().equals(rowTenantId)) {
            throw new SecurityException("Resource unavailable");
        }
    }

    public static void requireAssetWrite(Actor actor, UUID rowTenantId, UUID rowOwnerId) {
        requireTenant(actor, rowTenantId);
        if (actor.role() != TenantRole.ADMINISTRATOR
                && (actor.role() != TenantRole.ASSET_OWNER || !actor.principalId().equals(rowOwnerId))) {
            throw new SecurityException("Resource unavailable");
        }
    }

    public static void requireTicketStart(Actor actor, UUID rowTenantId, UUID assetOwnerId) {
        requireAssetWrite(actor, rowTenantId, assetOwnerId);
    }
}
