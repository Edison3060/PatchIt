package io.muzoo.ssc.resolve.domain;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class SlaPolicyHappyTest {
    public static void main(String[] args) {
        UUID tenant = UUID.fromString("11111111-1111-4111-8111-111111111111");
        UUID ticket = UUID.fromString("99999999-9999-4999-8999-999999999999");
        UUID finder = UUID.fromString("33333333-3333-4333-8333-333333333333");
        UUID log = UUID.fromString("44444444-4444-4444-8444-444444444444");
        UUID technician = UUID.fromString("66666666-6666-4666-8666-666666666666");
        UUID verifier = UUID.fromString("77777777-7777-4777-8777-777777777777");
        UUID admin = UUID.fromString("88888888-8888-4888-8888-888888888888");
        Instant opened = Instant.parse("2026-11-01T00:00:00Z");
        Instant due = Instant.parse("2026-11-03T00:00:00Z");
        SlaVerificationPolicy service = new SlaVerificationPolicy();
        var importActor = new SlaVerificationPolicy.Actor(tenant, admin, Set.of(SlaVerificationPolicy.Grant.POLICY_IMPORT, SlaVerificationPolicy.Grant.POLICY_READ));
        var workActor = new SlaVerificationPolicy.Actor(tenant, technician, Set.of(SlaVerificationPolicy.Grant.TICKET_WORK));
        var verifyActor = new SlaVerificationPolicy.Actor(tenant, verifier, Set.of(SlaVerificationPolicy.Grant.INDEPENDENT_VERIFY));
        var imported = service.register(importActor, tenant, ticket, finder, List.of(log), "rescore-provisional/0", opened, due);
        require(imported.clockAt(due) == SlaVerificationPolicy.Clock.ON_TIME);
        require(service.register(importActor, tenant, ticket, finder, List.of(log), "rescore-provisional/0", opened, due).equals(imported));
        service.beginWork(workActor, tenant, ticket, opened.plusSeconds(5));
        require(service.claimFix(workActor, tenant, ticket, opened.plusSeconds(10)).state() == SlaVerificationPolicy.State.AWAITING_RETEST);
        require(service.retest(verifyActor, tenant, ticket, UUID.randomUUID(), true, opened.plusSeconds(20)).state() == SlaVerificationPolicy.State.RESOLVED);
        require(service.audit(importActor).size() == 4);
        System.out.println("JR-014 SLA happy-case 5 checks PASSED");
    }
    private static void require(boolean result) {
        if (!result) throw new AssertionError("SLA happy case failed");
    }
}
