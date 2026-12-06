import io.muzoo.ssc.resolve.ingest.TaskParser;
import io.muzoo.ssc.resolve.repository.JdbcImportBatchRepository;
import io.muzoo.ssc.resolve.repository.ImportBatchRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

public final class JdbcImportSmoke {
    static int checks;
    static class Captured extends JdbcTemplate {
        String sql;
        Object[] values;
        int result = 1;
        boolean duplicateRows;
        @Override public int update(String query, Object... args) {
            sql = query;
            values = args;
            return result;
        }
        @Override public <T> List<T> query(String query, Mapper<T> mapper, Object... args) {
            sql = query;
            values = args;
            if (duplicateRows) {
                var record = new ImportBatchRepository.StoredBatch(UUID.randomUUID(), "a".repeat(64), "{}", 2, 2);
                @SuppressWarnings("unchecked") List<T> duplicates = (List<T>)(List<?>)List.of(record, record);
                return duplicates;
            }
            return List.of();
        }
    }
    static void check(boolean value) {
        checks++;
        if (!value) throw new AssertionError("Fail " + checks);
    }
    static void reject(Runnable r) {
        checks++;
        try { r.run(); throw new AssertionError("Expected failure on " + checks); }
        catch (IllegalStateException expected) {}
    }
    public static void main(String[] args) throws Exception {
        String source = Files.readString(Path.of(args[0]));
        var batch = new TaskParser().parse(source,
                UUID.fromString("11111111-1111-4111-8111-111111111111"), "rescore.provisional");
        Captured jdbc = new Captured();
        JdbcImportBatchRepository repo = new JdbcImportBatchRepository(jdbc);
        UUID id = UUID.randomUUID();
        check(repo.reserveBatch(batch, id));
        check(jdbc.sql.contains("INSERT INTO resolve.import_batches"));
        check(jdbc.sql.contains("ON CONFLICT (tenant_id, source_issuer, source_export_id) DO NOTHING"));
        check(jdbc.values.length == 5 && jdbc.values[0].equals(batch.tenantId())
                && jdbc.values[1].equals(id) && jdbc.values[3].equals(batch.exportId()));
        jdbc.result = 0;
        check(!repo.reserveBatch(batch, id));
        jdbc.result = 1;
        repo.writePayload(batch, id);
        check(jdbc.sql.contains("INSERT INTO resolve.source_import_payloads"));
        check(jdbc.values.length == 8 && jdbc.values[5].equals(batch.payloadSha256())
                && jdbc.values[6].equals(source) && jdbc.values[7].equals(2));
        repo.writeCandidate(batch, id, batch.tasks().get(0));
        check(jdbc.sql.contains("INSERT INTO resolve.source_import_records"));
        check(jdbc.values[0].equals(batch.tenantId())
                && jdbc.values[3].equals(batch.tasks().get(0).sourceFindingId()));
        check(jdbc.values[5].equals("[\"55555555-5555-4555-8555-555555555555\"]"));
        check(jdbc.values[10] instanceof Timestamp);
        repo.writeCandidate(batch, id, batch.tasks().get(1));
        check(jdbc.values[10] == null);
        check(jdbc.values[5].equals("[]"));
        check(repo.find(batch.tenantId(), batch.sourceIssuer(), batch.exportId()).isEmpty());
        check(jdbc.sql.contains("WHERE p.tenant_id = ? AND p.source_issuer = ? AND p.source_export_id = ?"));
        check(jdbc.values[0].equals(batch.tenantId()) && jdbc.values[1].equals(batch.sourceIssuer())
                && jdbc.values[2].equals(batch.exportId()));
        jdbc.duplicateRows = true;
        reject(() -> repo.find(batch.tenantId(), batch.sourceIssuer(), batch.exportId()));
        jdbc.result = 0;
        reject(() -> repo.writePayload(batch, id));
        reject(() -> repo.writeCandidate(batch, id, batch.tasks().get(0)));
        check(!jdbc.sql.contains("INSERT INTO resolve.tickets") && !jdbc.sql.contains("UPDATE resolve.tickets"));
        System.out.println("JdbcImportSmoke: " + checks + " synthetic SQL construction assertions PASS");
    }
}
