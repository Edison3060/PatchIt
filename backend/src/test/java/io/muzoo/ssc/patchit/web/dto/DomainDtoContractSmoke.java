package io.muzoo.ssc.patchit.web.dto;

import java.time.Instant;
import java.util.UUID;

public final class DomainDtoContractSmoke {
    private static int checks;
    private static final UUID TENANT = UUID.fromString("00000000-0000-4000-8000-000000000001");
    private static final UUID OTHER = UUID.fromString("00000000-0000-4000-8000-000000000002");
    private static UUID id(int tail) { return UUID.fromString(String.format("00000000-0000-4000-8000-%012d",tail)); }
    private static void pass(boolean condition) { if (!condition) throw new AssertionError(); checks++; }
    private static void rejects(Runnable action) {
        try { action.run(); throw new AssertionError("Expected rejection"); }
        catch (IllegalArgumentException | NullPointerException expected) { checks++; }
    }
    private static DomainDtoEnvelope assemble(UUID assetTenant, UUID owner, UUID ticketTenant, UUID referenceAsset) {
        var asset = new DomainDtoEnvelope.Asset(assetTenant, id(11), owner, "Server A");
        var batch = new DomainDtoEnvelope.ImportBatch(TENANT, id(12), "judgeit", id(13), "patchit-provisional/0");
        var ticket = new DomainDtoEnvelope.Ticket(ticketTenant, id(14), referenceAsset, id(12), "judgeit", id(15), "TRIAGE");
        var verification = new DomainDtoEnvelope.Verification(TENANT, id(16), id(14), id(17), "FAILED", Instant.parse("2026-11-01T00:00:00Z"));
        var sla = new DomainDtoEnvelope.SLAEvent(TENANT, id(18), id(14), "SOURCE_DUE_UNKNOWN", Instant.parse("2026-11-01T00:00:00Z"), null);
        var snapshot = new DomainDtoEnvelope.PostureSnapshot(TENANT, id(19), Instant.parse("2026-11-01T00:00:00Z"), Instant.parse("2026-11-02T00:00:00Z"), Instant.parse("2026-11-02T00:00:00Z"));
        return new DomainDtoEnvelope("patchit-domain/0", TENANT, asset, batch, ticket, verification, sla, snapshot);
    }
    public static void main(String[] args) {
        var good = assemble(TENANT, id(21), TENANT, id(11));
        pass(good.tenantId().equals(good.ticket().tenantId()));
        pass(!good.ticket().ticketId().equals(good.ticket().sourceFindingId()));
        pass(good.ticket().sourceFindingId().equals(id(15)));
        pass(good.asset().ownerPrincipalId().equals(id(21)));
        pass(good.slaEvent().dueAt() == null);
        rejects(() -> assemble(TENANT, null, TENANT, id(11)));
        rejects(() -> assemble(OTHER, id(21), TENANT, id(11)));
        rejects(() -> assemble(TENANT, id(21), OTHER, id(11)));
        rejects(() -> assemble(TENANT, id(21), TENANT, id(99)));
        rejects(() -> new DomainDtoEnvelope.Ticket(TENANT, id(14), id(11), id(12), "judgeit", id(15), "CLOSED"));
        rejects(() -> new DomainDtoEnvelope.Verification(TENANT, id(16), id(14), id(17), "CLAIMED", Instant.now()));
        rejects(() -> new DomainDtoEnvelope.SLAEvent(TENANT,id(18),id(14),"SOURCE_DUE_UNKNOWN",Instant.now(),Instant.now()));
        rejects(() -> new DomainDtoEnvelope.PostureSnapshot(TENANT, id(19), Instant.parse("2026-11-02T00:00:00Z"), Instant.parse("2026-11-01T00:00:00Z"), Instant.now()));
        rejects(() -> new DomainDtoEnvelope("patchit-domain/1", TENANT, good.asset(),good.importBatch(),good.ticket(),good.verification(),good.slaEvent(),good.postureSnapshot()));
        pass(good.verification().ticketId().equals(good.slaEvent().ticketId()));
        System.out.println("Domain DTO constructor checks PASS: " + checks);
    }
}
