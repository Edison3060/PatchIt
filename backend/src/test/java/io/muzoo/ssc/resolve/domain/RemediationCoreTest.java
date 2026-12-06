package io.muzoo.ssc.resolve.domain;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

public final class RemediationCoreTest {
    private static final UUID TENANT_A = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID TENANT_B = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
    private static final UUID FINDING = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID LOG = UUID.fromString("44444444-4444-4444-8444-444444444444");
    private static final Set<RemediationCore.Permission> ALL = Set.of(RemediationCore.Permission.values());
    private static int assertions;

    public static void main(String[] args) throws Exception {
        Path fixtures = Path.of(args[0]);
        RemediationCore core = new RemediationCore();
        RemediationCore.Actor alice = new RemediationCore.Actor(TENANT_A, UUID.randomUUID(), ALL);
        RemediationCore.Actor bob = new RemediationCore.Actor(TENANT_B, UUID.randomUUID(), ALL);
        RemediationCore.Actor reader = new RemediationCore.Actor(TENANT_A, UUID.randomUUID(), Set.of(RemediationCore.Permission.TICKET_READ));
        var a1 = core.createAsset(alice, "same.example");
        var a2 = core.createAsset(alice, "same.example");
        var b1 = core.createAsset(bob, "same.example");
        check(!a1.assetId().equals(a2.assetId()), "hostname must never establish asset identity");
        check(!a1.assetId().equals(b1.assetId()), "tenant assets must differ");
        ProvisionalRescoreAdapter adapter = new ProvisionalRescoreAdapter("rescore-local");
        String fixture = Files.readString(fixtures.resolve("valid-two-assets.json"));
        String importedJson = fixture.replace("55555555-5555-4555-8555-555555555551", a1.assetId().toString())
            .replace("55555555-5555-4555-8555-555555555552", a2.assetId().toString());
        var imported = adapter.read(importedJson);
        reject(SecurityException.class, () -> adapter.read(importedJson.replace("rescore-local", "untrusted-issuer")), "issuer namespace allowlist");
        check(imported.tasks().getFirst().finding().sourceLogIds().equals(List.of(LOG)), "source log immutable provenance");
        List<RemediationCore.Ticket> first = core.importTasks(alice, imported);
        check(first.size() == 2, "same finding on two assets creates two tickets");
        check(first.get(0).ticketId() != first.get(1).ticketId(), "ticket identities must differ");
        check(first.get(0).status() == RemediationCore.Status.TRIAGE, "fix claim is not verified resolved");
        check(core.audit(alice).stream().filter(e -> e.action().equals("TICKET_CREATED")).count() == 2, "exactly two audit ticket creates");
        var again = core.importTasks(alice, imported);
        check(first.equals(again), "repeat import idempotent");
        var alternateExport = new RemediationCore.Batch(TENANT_A, UUID.randomUUID(), "Rescore", imported.tasks());
        check(first.equals(core.importTasks(alice, alternateExport)), "same source mapping across different export IDs keeps ticket IDs");
        check(core.tickets(alice).size() == 2, "no duplicate persistent tickets");
        check(core.audit(alice).stream().filter(e -> e.action().equals("TICKET_CREATED")).count() == 2, "repeat import no duplicate audit side effects");
        check(core.finding(alice, "rescore-local", FINDING).cvssScore().compareTo(new BigDecimal("8.1")) == 0, "upstream score preserved");

        reject(IllegalArgumentException.class, () -> adapter.read(Files.readString(fixtures.resolve("invalid-unknown-field.json"))), "unknown/mutation field");
        reject(SecurityException.class, () -> adapter.read(Files.readString(fixtures.resolve("invalid-direct-research.json"))), "direct Research source rejected");
        reject(IllegalArgumentException.class, () -> adapter.read(Files.readString(fixtures.resolve("invalid-no-assets.json"))), "unmapped finding rejected");
        reject(IllegalArgumentException.class, () -> adapter.read(importedJson.replace("resolve-provisional/0", "resolve-provisional/99")), "unknown contract version");
        reject(IllegalArgumentException.class, () -> adapter.read(importedJson.replace("\"sourceApp\": \"Rescore\"", "\"sourceApp\": \"Rescore\", \"sourceApp\": \"Rescore\"")), "duplicate JSON key rejected");
        reject(IllegalArgumentException.class, () -> adapter.read(importedJson.replace("\"sourceFindingId\":", "\"arbitraryScoring\": 1, \"sourceFindingId\":")), "no unexpected field accepted");
        reject(IllegalArgumentException.class, () -> adapter.read(importedJson.replace("\"cvssScore\": 8.1", "\"cvssScore\": 11")), "invalid CVSS bounded");
        reject(IllegalArgumentException.class, () -> adapter.read(importedJson.replace("\"cvssScore\": 8.1", "\"cvssScore\": \"8.1\"")), "CVSS type validated");
        reject(IllegalArgumentException.class, () -> adapter.read(importedJson + " {}"), "trailing JSON rejected");
        reject(IllegalArgumentException.class, () -> adapter.read("x".repeat(1_000_001)), "oversized file rejected");

        reject(SecurityException.class, () -> core.importTasks(reader, imported), "read-only actor cannot import");
        reject(SecurityException.class, () -> core.createAsset(reader, "bypass"), "read-only actor cannot create assets");
        reject(SecurityException.class, () -> core.importTasks(bob, imported), "tenant mismatch from uploaded JSON");
        check(core.tickets(bob).isEmpty(), "tenant B cannot read tenant A tickets");
        check(core.audit(bob).stream().noneMatch(e -> e.action().equals("TICKET_CREATED")), "tenant B cannot read tenant A audits");
        check(core.finding(bob, "rescore-local", FINDING) == null, "tenant B cannot read tenant A finding");

        RemediationCore.Finding existing = imported.tasks().getFirst().finding();
        RemediationCore.Finding modifiedScore = new RemediationCore.Finding(TENANT_A, "rescore-local", FINDING, List.of(LOG), "LOW", new BigDecimal("1.0"));
        var malicious = new RemediationCore.Batch(TENANT_A, UUID.randomUUID(), "Rescore", List.of(new RemediationCore.Task(modifiedScore, List.of(a1.assetId()))));
        reject(IllegalStateException.class, () -> core.importTasks(alice, malicious), "source score rewrite rejected");
        check(core.finding(alice, "rescore-local", FINDING).equals(existing), "conflict did not alter source finding");
        check(core.tickets(alice).size() == 2, "conflict did not mutate tickets");

        UUID unknown = UUID.randomUUID();
        var unknownAsset = new RemediationCore.Batch(TENANT_A, UUID.randomUUID(), "Rescore", List.of(new RemediationCore.Task(existing, List.of(unknown))));
        reject(SecurityException.class, () -> core.importTasks(alice, unknownAsset), "hostname/IP alone cannot create an asset match");
        var crossAsset = new RemediationCore.Batch(TENANT_A, UUID.randomUUID(), "Rescore", List.of(new RemediationCore.Task(existing, List.of(b1.assetId()))));
        reject(SecurityException.class, () -> core.importTasks(alice, crossAsset), "cross tenant asset id refused");
        var duplicated = new RemediationCore.Batch(TENANT_A, UUID.randomUUID(), "Rescore", List.of(new RemediationCore.Task(existing, List.of(a1.assetId())), new RemediationCore.Task(existing, List.of(a1.assetId()))));
        reject(IllegalArgumentException.class, () -> core.importTasks(alice, duplicated), "duplicate ticket key in same import fails atomically");
        check(core.tickets(alice).size() == 2, "failed imports have no ticket side effects");
        UUID newFindingId = UUID.randomUUID();
        var newFinding = new RemediationCore.Finding(TENANT_A, "rescore-local", newFindingId, List.of(LOG), "MEDIUM", new BigDecimal("5.0"));
        var partial = new RemediationCore.Batch(TENANT_A, UUID.randomUUID(), "Rescore", List.of(
            new RemediationCore.Task(newFinding, List.of(a1.assetId())),
            new RemediationCore.Task(existing, List.of(unknown))));
        reject(SecurityException.class, () -> core.importTasks(alice, partial), "failed multi-task import is atomic");
        check(core.finding(alice, "rescore-local", newFindingId) == null, "failed batch leaves no partial finding");
        check(core.tickets(alice).size() == 2, "failed batch leaves no partial ticket");

        String bImportJson = importedJson.replace(TENANT_A.toString(), TENANT_B.toString())
            .replace(a1.assetId().toString(), b1.assetId().toString())
            .replace(a2.assetId().toString(), b1.assetId().toString());
        final String duplicateAssetJson = bImportJson;
        reject(IllegalArgumentException.class, () -> adapter.read(duplicateAssetJson), "duplicate asset ids refused");
        String quotedAssetId = "\"" + b1.assetId() + "\"";
        bImportJson = bImportJson.replaceFirst(quotedAssetId + "\\s*,\\s*" + quotedAssetId, quotedAssetId);
        var bBatch = adapter.read(bImportJson);
        check(core.importTasks(bob, bBatch).size() == 1, "same producer finding separate in another tenant");
        check(core.tickets(alice).size() == 2, "same source id across tenants does not merge");
        check(core.tickets(bob).size() == 1, "second tenant owns only own ticket");

        try (ExecutorService executor = Executors.newFixedThreadPool(8)) {
            CountDownLatch ready = new CountDownLatch(8);
            CountDownLatch release = new CountDownLatch(1);
            List<Future<List<RemediationCore.Ticket>>> futures = new ArrayList<>();
            for (int i = 0; i < 40; i++) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    release.await();
                    return core.importTasks(alice, imported);
                }));
            }
            check(ready.await(5, TimeUnit.SECONDS), "8 concurrent imports ready before release");
            release.countDown();
            Set<List<RemediationCore.Ticket>> results = new HashSet<>();
            for (Future<List<RemediationCore.Ticket>> future : futures) results.add(future.get());
            check(results.size() == 1, "40 concurrent imports returned same tickets");
            check(core.tickets(alice).size() == 2, "concurrent import never duplicates tickets");
            check(core.audit(alice).stream().filter(e -> e.action().equals("TICKET_CREATED")).count() == 2, "concurrent import never duplicates audit events");
        }

        for (int i = 0; i < 1000; i++) {
            final String malformed = "{".repeat(i % 25) + "x" + "]".repeat(i % 7);
            reject(IllegalArgumentException.class, () -> adapter.read(malformed), "malformed JSON fuzz input " + i);
        }
        System.out.println("PASS " + assertions + " assertions including success, rejection, atomicity, tenant isolation and 40-way concurrency");
    }

    private static void check(boolean pass, String message) {
        assertions++;
        if (!pass) throw new AssertionError(message);
    }

    private static void reject(Class<? extends Throwable> wanted, Throwing action, String message) throws Exception {
        assertions++;
        try {
            action.run();
        } catch (Throwable thrown) {
            if (wanted.isInstance(thrown)) return;
            throw new AssertionError(message + " wrong error: " + thrown, thrown);
        }
        throw new AssertionError(message + " unexpectedly allowed");
    }

    private interface Throwing {
        void run() throws Exception;
    }
}
