package io.muzoo.ssc.patchit.domain;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class SlaPolicyNegativeTest {
    public static void main(String[] args) {
        UUID tenant = UUID.fromString("11111111-1111-4111-8111-111111111111");
        UUID ticket = UUID.randomUUID();
        UUID source = UUID.randomUUID();
        UUID user = UUID.randomUUID();
        Instant start = Instant.parse("2026-11-01T00:00:00Z");
        SlaVerificationPolicy policy = new SlaVerificationPolicy();
        var importer = new SlaVerificationPolicy.Actor(tenant, user, Set.of(SlaVerificationPolicy.Grant.POLICY_IMPORT, SlaVerificationPolicy.Grant.POLICY_READ));
        var worker = new SlaVerificationPolicy.Actor(tenant, user, Set.of(SlaVerificationPolicy.Grant.TICKET_WORK, SlaVerificationPolicy.Grant.INDEPENDENT_VERIFY));
        var outsider = new SlaVerificationPolicy.Actor(UUID.randomUUID(), UUID.randomUUID(), Set.of(SlaVerificationPolicy.Grant.POLICY_READ));
        policy.register(importer, tenant, ticket, source, List.of(), null, start, null);
        reject(SecurityException.class, () -> policy.snapshot(outsider, tenant, ticket));
        reject(UnsupportedOperationException.class, () -> policy.pauseClock(worker, tenant, ticket, start, "not approved"));
        reject(UnsupportedOperationException.class, () -> policy.reopen(worker, tenant, ticket, start));
        policy.beginWork(worker, tenant, ticket, start.plusSeconds(1));
        policy.claimFix(worker, tenant, ticket, start.plusSeconds(2));
        reject(SecurityException.class, () -> policy.retest(worker, tenant, ticket, UUID.randomUUID(), true, start.plusSeconds(3)));
        reject(IllegalStateException.class, () -> policy.register(importer, tenant, ticket, source, List.of(), "rev/1", start, start.plusSeconds(10)));
        if (policy.snapshot(importer, tenant, ticket).state() != SlaVerificationPolicy.State.AWAITING_RETEST || policy.audit(importer).size() != 3) {
            throw new AssertionError("Rejected mutation changed policy state");
        }
        System.out.println("JR-015 SLA negative-case 6 checks PASSED");
    }
    private static void reject(Class<? extends Throwable> expected, Runnable task) {
        try {
            task.run();
            throw new AssertionError("Security-negative operation accepted");
        } catch (Throwable actual) {
            if (!expected.isInstance(actual)) throw new AssertionError("Unexpected exception " + actual, actual);
        }
    }
}
