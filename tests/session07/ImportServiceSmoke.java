import io.muzoo.ssc.resolve.ingest.TaskParser;
import io.muzoo.ssc.resolve.repository.ImportBatchRepository;
import io.muzoo.ssc.resolve.service.TaskImportService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.transaction.annotation.Transactional;

public final class ImportServiceSmoke {
    private static final UUID TENANT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final String ISSUER = "rescore.provisional";
    private static int checks;

    static class Store implements ImportBatchRepository {
        record State(UUID id, String hash, String body, int expected, int appended) {}
        final Map<String, State> byKey = new HashMap<>();
        int reserveCalls;
        int payloadWrites;
        int candidateWrites;
        int failAtCandidate = -1;
        boolean missingJournal;

        private static String key(TaskParser.ParsedBatch b) { return key(b.tenantId(), b.sourceIssuer(), b.exportId()); }
        private static String key(UUID t, String i, UUID e) {return t + "|" + i + "|" + e;}

        @Override public synchronized boolean reserveBatch(TaskParser.ParsedBatch b, UUID id) {
            reserveCalls++;
            if (byKey.containsKey(key(b))) return false;
            byKey.put(key(b), new State(id, "", "", 0, 0));
            return true;
        }

        @Override public synchronized void writePayload(TaskParser.ParsedBatch b, UUID id) {
            payloadWrites++;
            State stored = byKey.get(key(b));
            if (!stored.id().equals(id)) throw new IllegalStateException("Wrong batch");
            byKey.put(key(b), new State(id, b.payloadSha256(), b.rawPayload(), b.tasks().size(), 0));
        }

        @Override public synchronized void writeCandidate(TaskParser.ParsedBatch b, UUID id, TaskParser.SourceTask task) {
            candidateWrites++;
            if (candidateWrites == failAtCandidate) throw new IllegalStateException("Injected JDBC error");
            State stored = byKey.get(key(b));
            if (!stored.id().equals(id)) throw new IllegalStateException("Wrong batch");
            byKey.put(key(b), new State(id, stored.hash(), stored.body(), stored.expected(), stored.appended() + 1));
        }

        @Override public synchronized Optional<StoredBatch> find(UUID tenant, String issuer, UUID export) {
            if (missingJournal) return Optional.empty();
            State value = byKey.get(key(tenant, issuer, export));
            if (value == null || value.hash().isBlank()) return Optional.empty();
            return Optional.of(new StoredBatch(value.id(), value.hash(), value.body(), value.expected(), value.appended()));
        }
    }

    static void check(boolean condition) {
        checks++;
        if (!condition) throw new AssertionError("Fail check " + checks);
    }

    static void reject(Runnable command) {
        checks++;
        try { command.run(); throw new AssertionError("Rejected check " + checks); }
        catch (SecurityException | IllegalArgumentException | IllegalStateException expected) { }
    }

    public static void main(String[] args) throws Exception {
        String raw = Files.readString(Path.of(args[0]));
        Store store = new Store();
        TaskImportService disabled = new TaskImportService(store, false);
        reject(() -> disabled.importValidatedInternal(TENANT, ISSUER, raw));
        check(store.reserveCalls == 0);
        TaskImportService service = new TaskImportService(store, true);
        var first = service.importValidatedInternal(TENANT, ISSUER, raw);
        check(first.contractVersion().equals("resolve-import-journal/0"));
        check(first.tenantId().equals(TENANT));
        check(first.sourceIssuer().equals(ISSUER));
        check(first.exportId().equals(UUID.fromString("22222222-2222-4222-8222-222222222222")));
        check(first.status().equals("PENDING_ASSET_REVIEW"));
        check(first.stagedRecordCount() == 2);
        check(!first.replayed());
        check(store.reserveCalls == 1 && store.payloadWrites == 1 && store.candidateWrites == 2);
        var again = service.importValidatedInternal(TENANT, ISSUER, raw);
        check(again.replayed());
        check(again.importBatchId().equals(first.importBatchId()));
        check(store.reserveCalls == 2 && store.payloadWrites == 1 && store.candidateWrites == 2);
        reject(() -> service.importValidatedInternal(TENANT, ISSUER, raw.replace("9.8", "9.9")));
        check(store.payloadWrites == 1 && store.candidateWrites == 2);
        reject(() -> service.importValidatedInternal(UUID.randomUUID(), ISSUER, raw));
        reject(() -> service.importValidatedInternal(TENANT, "unknown.issuer", raw));
        reject(() -> service.importValidatedInternal(TENANT, ISSUER, raw.replace("resolve-rescore/0", "resolve-rescore/8")));
        check(store.reserveCalls == 3);
        Store blank = new Store();
        blank.byKey.put(Store.key(TENANT, ISSUER,
                UUID.fromString("22222222-2222-4222-8222-222222222222")),
                new Store.State(UUID.randomUUID(), "", "", 0, 0));
        reject(() -> new TaskImportService(blank, true).importValidatedInternal(TENANT, ISSUER, raw));
        check(blank.candidateWrites == 0);
        Store failing = new Store();
        failing.failAtCandidate = 2;
        reject(() -> new TaskImportService(failing, true).importValidatedInternal(TENANT, ISSUER, raw));
        check(failing.candidateWrites == 2);
        check(failing.payloadWrites == 1);
        check(TaskImportService.class.getMethod("importValidatedInternal", UUID.class, String.class, String.class)
                .isAnnotationPresent(Transactional.class));
        String newExport = raw.replace("22222222-2222-4222-8222-222222222222",
                "77777777-7777-4777-8777-777777777777");
        var fresh = service.importValidatedInternal(TENANT, ISSUER, newExport);
        check(!fresh.replayed() && !fresh.importBatchId().equals(first.importBatchId()));
        check(store.payloadWrites == 2 && store.candidateWrites == 4);
        check(store.byKey.size() == 2);
        Store incomplete = new Store();
        TaskImportService incompleteService = new TaskImportService(incomplete, true);
        incompleteService.importValidatedInternal(TENANT, ISSUER, raw);
        String missingKey = Store.key(TENANT, ISSUER,
                UUID.fromString("22222222-2222-4222-8222-222222222222"));
        Store.State complete = incomplete.byKey.get(missingKey);
        incomplete.byKey.put(missingKey, new Store.State(complete.id(), complete.hash(),
                complete.body(), complete.expected(), complete.appended() - 1));
        reject(() -> incompleteService.importValidatedInternal(TENANT, ISSUER, raw));
        check(incomplete.payloadWrites == 1 && incomplete.candidateWrites == 2);
        System.out.println("ImportServiceSmoke: " + checks + " synthetic assertions PASS");
    }
}
