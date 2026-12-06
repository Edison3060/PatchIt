package io.muzoo.ssc.resolve.security;

import java.util.UUID;

public final class TenantGuardSmoke {
    private static int checks;

    public static void main(String[] args) {
        UUID tenantA = UUID.fromString("22222222-2222-4222-8222-222222222222");
        UUID tenantB = UUID.fromString("88888888-8888-4888-8888-888888888888");
        UUID owner = UUID.fromString("11111111-1111-4111-8111-111111111111");
        UUID other = UUID.fromString("99999999-9999-4999-8999-999999999999");
        TenantGuard.Actor assetOwner = new TenantGuard.Actor(owner, tenantA, TenantRole.ASSET_OWNER);
        TenantGuard.Actor admin = new TenantGuard.Actor(other, tenantA, TenantRole.ADMINISTRATOR);
        TenantGuard.requireTenant(assetOwner, tenantA);
        checks++;
        TenantGuard.requireAssetWrite(assetOwner, tenantA, owner);
        checks++;
        TenantGuard.requireTicketStart(assetOwner, tenantA, owner);
        checks++;
        TenantGuard.requireAssetWrite(admin, tenantA, owner);
        checks++;
        deny(() -> TenantGuard.requireTenant(assetOwner, tenantB));
        deny(() -> TenantGuard.requireAssetWrite(assetOwner, tenantB, owner));
        deny(() -> TenantGuard.requireAssetWrite(assetOwner, tenantA, other));
        deny(() -> TenantGuard.requireTicketStart(assetOwner, tenantA, other));
        deny(() -> TenantGuard.requireAssetWrite(admin, tenantB, owner));
        for (TenantRole role : new TenantRole[] {TenantRole.TEAM_MEMBER, TenantRole.VERIFIER, TenantRole.RISK_APPROVER}) {
            TenantGuard.Actor actor = new TenantGuard.Actor(owner, tenantA, role);
            deny(() -> TenantGuard.requireAssetWrite(actor, tenantA, owner));
        }
        try {
            new TenantGuard.Actor(owner, tenantA, null);
            throw new AssertionError("Null role accepted");
        } catch (NullPointerException expected) {
            checks++;
        }
        System.out.println("TenantGuard: " + checks + " positive/negative checks passed");
    }

    private static void deny(Runnable action) {
        try {
            action.run();
            throw new AssertionError("Authorization unexpectedly allowed");
        } catch (SecurityException expected) {
            checks++;
        }
    }
}
