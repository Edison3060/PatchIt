package io.muzoo.ssc.resolve.domain;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class Session02ContractTest {
    private static final UUID TENANT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID OTHER = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
    private static final UUID TICKET = UUID.fromString("99999999-9999-4999-8999-999999999999");
    private static final UUID FINDING = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID LOG = UUID.fromString("44444444-4444-4444-8444-444444444444");
    private static final UUID ASSET = UUID.fromString("55555555-5555-4555-8555-555555555551");
    private static final UUID ENGINEER = UUID.fromString("66666666-6666-4666-8666-666666666666");
    private static final UUID VERIFIER = UUID.fromString("77777777-7777-4777-8777-777777777777");
    private static final UUID APPROVER = UUID.fromString("88888888-8888-4888-8888-888888888888");
    private static final Instant START = Instant.parse("2026-11-01T00:00:00Z");
    private static final Instant DUE = Instant.parse("2026-11-03T00:00:00Z");
    private static int assertions;

    public static void main(String[] args) throws Exception {
        SlaVerificationPolicy policy = new SlaVerificationPolicy();
        var importer = actor(TENANT, APPROVER, SlaVerificationPolicy.Grant.POLICY_IMPORT, SlaVerificationPolicy.Grant.POLICY_READ);
        var engineer = actor(TENANT, ENGINEER, SlaVerificationPolicy.Grant.TICKET_WORK, SlaVerificationPolicy.Grant.POLICY_READ);
        var verifier = actor(TENANT, VERIFIER, SlaVerificationPolicy.Grant.INDEPENDENT_VERIFY, SlaVerificationPolicy.Grant.POLICY_READ);
        var approver = actor(TENANT, APPROVER, SlaVerificationPolicy.Grant.RISK_APPROVE, SlaVerificationPolicy.Grant.POLICY_READ);
        var outsider = actor(OTHER, VERIFIER, SlaVerificationPolicy.Grant.POLICY_READ, SlaVerificationPolicy.Grant.INDEPENDENT_VERIFY, SlaVerificationPolicy.Grant.METRICS_EXPORT);
        var source = policy.register(importer, TENANT, TICKET, FINDING, List.of(LOG), "rescore-provisional/0", START, DUE);
        ok(source.dueAt().equals(DUE) && source.sourceLogIds().equals(List.of(LOG)), "SLA source and log preserved");
        ok(source.clockAt(DUE) == SlaVerificationPolicy.Clock.ON_TIME, "exact deadline not yet breach");
        ok(source.clockAt(DUE.plusSeconds(1)) == SlaVerificationPolicy.Clock.BREACHED, "breach after due");
        ok(policy.register(importer, TENANT, TICKET, FINDING, List.of(LOG), "rescore-provisional/0", START, DUE).equals(source), "identical import idempotent");
        ok(policy.audit(importer).size() == 1, "idempotent event count");
        reject(IllegalStateException.class, () -> policy.register(importer, TENANT, TICKET, FINDING, List.of(LOG), "rescore-provisional/0", START, DUE.plusSeconds(100)), "changed due rejected");
        reject(SecurityException.class, () -> policy.snapshot(outsider, TENANT, TICKET), "cross tenant read denied");
        reject(SecurityException.class, () -> policy.beginWork(outsider, TENANT, TICKET, START.plusSeconds(1)), "cross tenant write denied");
        reject(SecurityException.class, () -> policy.claimFix(importer, TENANT, TICKET, START.plusSeconds(2)), "unauthorized state denied");
        reject(UnsupportedOperationException.class, () -> policy.pauseClock(engineer, TENANT, TICKET, START.plusSeconds(1), "unknown"), "unapproved pause rejected");
        reject(UnsupportedOperationException.class, () -> policy.reopen(engineer, TENANT, TICKET, START.plusSeconds(1)), "unapproved reopen rejected");
        var inProgress = policy.beginWork(engineer, TENANT, TICKET, START.plusSeconds(10));
        ok(inProgress.state() == SlaVerificationPolicy.State.IN_PROGRESS, "work started");
        reject(IllegalArgumentException.class, () -> policy.claimFix(engineer, TENANT, TICKET, START), "backdated fix rejected");
        var awaiting = policy.claimFix(engineer, TENANT, TICKET, START.plusSeconds(15));
        ok(awaiting.state() == SlaVerificationPolicy.State.AWAITING_RETEST && awaiting.independentlyVerifiedAt() == null, "claim not verification");
        reject(SecurityException.class, () -> policy.retest(engineer, TENANT, TICKET, UUID.randomUUID(), true, START.plusSeconds(20)), "engineer without verifier grant rejected");
        var selfVerifier = actor(TENANT, ENGINEER, SlaVerificationPolicy.Grant.INDEPENDENT_VERIFY);
        reject(SecurityException.class, () -> policy.retest(selfVerifier, TENANT, TICKET, UUID.randomUUID(), true, START.plusSeconds(20)), "self retest rejected");
        reject(NullPointerException.class, () -> policy.retest(verifier, TENANT, TICKET, null, true, START.plusSeconds(20)), "no independent evidence rejected");
        reject(SecurityException.class, () -> policy.acceptRisk(engineer, TENANT, TICKET, "approved exceptional business need", START.plus(2, ChronoUnit.DAYS), START.plusSeconds(20)), "work role cannot approve risk");
        var risk = policy.acceptRisk(approver, TENANT, TICKET, "documented business exception", START.plus(2, ChronoUnit.DAYS), START.plusSeconds(20));
        ok(risk.activeRiskAt(START.plus(1, ChronoUnit.DAYS)), "risk active before expiry");
        ok(!risk.activeRiskAt(START), "risk cannot be active before approval");
        ok(!risk.activeRiskAt(START.plus(2, ChronoUnit.DAYS)), "risk expires at instant");
        ok(risk.state() == SlaVerificationPolicy.State.AWAITING_RETEST, "risk never implies resolution");
        reject(IllegalArgumentException.class, () -> policy.acceptRisk(approver, TENANT, TICKET, "short", START.plus(3, ChronoUnit.DAYS), START.plusSeconds(21)), "short risk justification rejected");
        reject(IllegalArgumentException.class, () -> policy.acceptRisk(approver, TENANT, TICKET, "documented business exception", START.plusSeconds(21), START.plusSeconds(21)), "nonfuture risk expiry rejected");
        reject(IllegalArgumentException.class, () -> policy.acceptRisk(approver, TENANT, TICKET, "documented business exception", START.plus(91, ChronoUnit.DAYS), START.plusSeconds(21)), "provisional 90-day risk ceiling enforced");
        var failed = policy.retest(verifier, TENANT, TICKET, UUID.randomUUID(), false, START.plusSeconds(25));
        ok(failed.state() == SlaVerificationPolicy.State.IN_PROGRESS && failed.independentlyVerifiedAt() == null, "failed retest returns to work");
        var claimedAgain = policy.claimFix(engineer, TENANT, TICKET, START.plusSeconds(30));
        ok(claimedAgain.retestEvidenceId() == null, "a new fix claim clears failed retest evidence");
        var resolved = policy.retest(verifier, TENANT, TICKET, UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb"), true, DUE.plusSeconds(4));
        ok(resolved.state() == SlaVerificationPolicy.State.RESOLVED && resolved.clockAt(DUE.plus(1, ChronoUnit.DAYS)) == SlaVerificationPolicy.Clock.BREACHED, "late resolution remains breached");
        ok(resolved.clockAt(DUE.minus(1, ChronoUnit.DAYS)) == SlaVerificationPolicy.Clock.ON_TIME, "future verification cannot affect earlier SLA snapshot");
        ok(!resolved.activeRiskAt(DUE.plusSeconds(2)), "resolved not risk accepted");
        reject(IllegalStateException.class, () -> policy.acceptRisk(approver, TENANT, TICKET, "approved business exception", DUE.plus(3, ChronoUnit.DAYS), DUE.plusSeconds(5)), "risk on resolved denied");
        reject(IllegalStateException.class, () -> policy.retest(verifier, TENANT, TICKET, UUID.randomUUID(), true, DUE.plusSeconds(5)), "repeated verification denied");
        ok(policy.audit(importer).size() == 7, "audit count without rejected mutation");
        ok(policy.audit(outsider).isEmpty(), "cross tenant audit hidden");
        var unknown = policy.register(importer, TENANT, UUID.randomUUID(), UUID.randomUUID(), List.of(), null, START, null);
        ok(unknown.clockAt(DUE.plusSeconds(1)) == SlaVerificationPolicy.Clock.UNKNOWN, "missing source due tracked as unknown, never invented");
        reject(IllegalArgumentException.class, () -> policy.register(importer, TENANT, UUID.randomUUID(), FINDING, List.of(), null, START, DUE), "due without source policy rejected");

        PostureMetricsAdapter adapter = new PostureMetricsAdapter();
        var exporter = actor(TENANT, APPROVER, SlaVerificationPolicy.Grant.METRICS_EXPORT);
        var asset2 = UUID.fromString("55555555-5555-4555-8555-555555555552");
        var ticket2 = UUID.fromString("99999999-9999-4999-8999-999999999992");
        var rows = List.of(
                new PostureMetricsAdapter.TicketMeasure(TENANT, TICKET, ASSET, "HIGH", START, DUE, SlaVerificationPolicy.State.RESOLVED, DUE.plusSeconds(4), DUE.plusSeconds(4), null, null),
                new PostureMetricsAdapter.TicketMeasure(TENANT, ticket2, asset2, "CRITICAL", START, null, SlaVerificationPolicy.State.AWAITING_RETEST, START.plusSeconds(15), null, START.plusSeconds(20), START.plus(5, ChronoUnit.DAYS)));
        var request = new PostureMetricsAdapter.Request(TENANT, UUID.fromString("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee"), START, START.plus(10, ChronoUnit.DAYS), DUE.plus(1, ChronoUnit.DAYS), 2, rows);
        var metrics = adapter.calculate(exporter, request);
        ok(metrics.ticketPopulation() == 2 && metrics.verifiedResolvedInWindow() == 1, "unique snapshot and resolution counts");
        ok(metrics.openTicketsAtCutoff() == 1 && metrics.assetsStillVulnerableAtCutoff() == 1, "vulnerable asset counts");
        ok(metrics.slaBreachedAtCutoff() == 1 && metrics.unknownDueAtAtCutoff() == 1, "breached and unknown separated");
        ok(metrics.pendingIndependentRetestAtCutoff() == 1 && metrics.riskAcceptedActiveAtCutoff() == 1, "pending independent retest and exception counted");
        ok(metrics.meanVerifiedRemediationSeconds() == 172804, "verified MTTR uses elapsed seconds and only resolved in window");
        ok(metrics.openBySeverity().get("CRITICAL") == 1 && metrics.openBySeverity().get("HIGH") == 0, "producer severity not rescored");
        reject(SecurityException.class, () -> adapter.calculate(outsider, request), "cross tenant metrics denied");
        reject(SecurityException.class, () -> adapter.calculate(engineer, request), "no export grant denied");
        reject(SecurityException.class, () -> adapter.calculate(exporter, new PostureMetricsAdapter.Request(TENANT, UUID.randomUUID(), START, DUE, DUE, 1, List.of(new PostureMetricsAdapter.TicketMeasure(OTHER, UUID.randomUUID(), ASSET, "HIGH", START, DUE, SlaVerificationPolicy.State.IN_PROGRESS, START.plusSeconds(1), null, null, null)))), "foreign tenant row rejected");
        reject(IllegalArgumentException.class, () -> adapter.calculate(exporter, new PostureMetricsAdapter.Request(TENANT, UUID.randomUUID(), START, DUE.plusSeconds(2), DUE, 2, List.of(rows.getFirst(), rows.getFirst()))), "duplicate ticket row rejected");
        reject(IllegalArgumentException.class, () -> adapter.calculate(exporter, new PostureMetricsAdapter.Request(TENANT, UUID.randomUUID(), START, START.plus(10, ChronoUnit.DAYS), DUE.plus(1, ChronoUnit.DAYS), 0, rows)), "denominator inconsistency rejected");
        reject(IllegalArgumentException.class, () -> new PostureMetricsAdapter.TicketMeasure(TENANT, UUID.randomUUID(), ASSET, "CRITICAL", START, DUE, SlaVerificationPolicy.State.RESOLVED, START.plusSeconds(1), null, null, null), "unverified resolved row rejected");
        reject(IllegalArgumentException.class, () -> new PostureMetricsAdapter.Request(TENANT, UUID.randomUUID(), DUE, START, DUE, 2, rows), "reversed window rejected");
        var afterCutoffRisk = new PostureMetricsAdapter.TicketMeasure(TENANT, UUID.randomUUID(), ASSET,
                "HIGH", START, DUE, SlaVerificationPolicy.State.IN_PROGRESS, START.plusSeconds(1), null,
                DUE.plus(2, ChronoUnit.DAYS), DUE.plus(3, ChronoUnit.DAYS));
        var futureWaiverInput = new PostureMetricsAdapter.Request(TENANT, UUID.randomUUID(), START,
                START.plus(10, ChronoUnit.DAYS), DUE.plus(1, ChronoUnit.DAYS), 1, List.of(afterCutoffRisk));
        ok(adapter.calculate(exporter, futureWaiverInput).riskAcceptedActiveAtCutoff() == 0,
                "future risk approval cannot retroactively suppress open risk");
        var afterCutoffState = new PostureMetricsAdapter.TicketMeasure(TENANT, UUID.randomUUID(), ASSET,
                "HIGH", START, DUE, SlaVerificationPolicy.State.IN_PROGRESS, DUE.plus(2, ChronoUnit.DAYS),
                null, null, null);
        reject(IllegalArgumentException.class, () -> adapter.calculate(exporter,
                new PostureMetricsAdapter.Request(TENANT, UUID.randomUUID(), START,
                        START.plus(10, ChronoUnit.DAYS), DUE.plus(1, ChronoUnit.DAYS), 1, List.of(afterCutoffState))),
                "future state observation cannot count as historical state");
        reject(IllegalArgumentException.class, () -> new PostureMetricsAdapter.TicketMeasure(TENANT,
                UUID.randomUUID(), ASSET, "HIGH", START, DUE, SlaVerificationPolicy.State.IN_PROGRESS,
                START.plusSeconds(1), null, null, DUE.plus(1, ChronoUnit.DAYS)),
                "risk expiry without approval instant rejected");

        String json = adapter.exportJson(exporter, request);
        ok(json.contains("\"completeness\":\"PROVISIONAL_UNVERIFIED\""), "never claims verified consumer integration");
        ok(!json.contains(FINDING.toString()) && !json.contains(LOG.toString()), "aggregate contains no finding or log IDs");
        Files.writeString(Path.of(args[0]), json);
        var pool = Executors.newFixedThreadPool(6);
        try {
            var latch = new CountDownLatch(1);
            var futures = new ArrayList<java.util.concurrent.Future<?>>();
            for (int i = 0; i < 40; i++) {
                futures.add(pool.submit(() -> {
                    try {
                        latch.await();
                        var local = policy.register(importer, TENANT, TICKET, FINDING, List.of(LOG), "rescore-provisional/0", START, DUE);
                        if (local.state() != SlaVerificationPolicy.State.RESOLVED) throw new AssertionError("Lost resolved state");
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        throw new AssertionError(ex);
                    }
                }));
            }
            latch.countDown();
            for (var future : futures) future.get(15, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        ok(policy.audit(importer).size() == 8, "concurrent reimports create no audit events");
        System.out.println("Session 02 policy/handoff Java assertions: " + assertions + " PASSED");
    }

    private static SlaVerificationPolicy.Actor actor(UUID tenant, UUID user, SlaVerificationPolicy.Grant... grants) {
        return new SlaVerificationPolicy.Actor(tenant, user, Set.of(grants));
    }

    private static void reject(Class<? extends Throwable> expected, Runnable action, String description) {
        assertions++;
        try {
            action.run();
            throw new AssertionError(description + ": accepted forbidden action");
        } catch (Throwable exception) {
            if (!expected.isInstance(exception)) throw new AssertionError(description + ": unexpected " + exception, exception);
        }
    }

    private static void ok(boolean success, String description) {
        assertions++;
        if (!success) throw new AssertionError(description);
    }
}
