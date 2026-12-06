package io.muzoo.ssc.resolve;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.resolve.service.TaskImportService;
import io.muzoo.ssc.resolve.service.TaskImportService.ImportResult;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "RESOLVE_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/resolve_test_session08_[a-z0-9]+")
class ImportJournalDatabaseTest {
    private static final UUID TENANT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final String ISSUER = "rescore.provisional";
    private static final String USER = "resolve_test";

    @Test
    void migratesFreshDatabaseAndKeepsImportsAtomicAndPrivate() throws Exception {
        String jdbcUrl = System.getenv("RESOLVE_TEST_DATABASE_URL");
        String password = UUID.randomUUID().toString();
        try (var connection = DriverManager.getConnection(jdbcUrl, USER, password);
                var statement = connection.createStatement();
                var rows = statement.executeQuery("SELECT to_regnamespace('resolve') IS NULL")) {
            assertTrue(rows.next() && rows.getBoolean(1), "Database must be fresh and disposable");
        }
        String raw = Files.readString(Path.of("../contracts/fixtures/session-07/valid-remediation.json"));
        try (var context = SpringApplication.run(ResolveApplication.class,
                "--spring.datasource.url=" + jdbcUrl, "--spring.datasource.username=" + USER,
                "--spring.datasource.password=" + password,
                "--spring.datasource.hikari.data-source-properties.socketTimeout=10",
                "--APP_SESSION_SECRET=" + UUID.randomUUID(), "--APP_CORS_ORIGINS=http://127.0.0.1",
                "--server.address=127.0.0.1", "--server.port=0", "--resolve.import.internal-enabled=true")) {
            var jdbc = context.getBean(JdbcTemplate.class);
            var service = context.getBean(TaskImportService.class);
            assertTrue(AopUtils.isAopProxy(service));
            assertEquals(List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10", "11", "12", "13", "14", "15", "16", "17", "18", "19", "20", "21"), jdbc.queryForList("""
                    SELECT version FROM resolve.flyway_schema_history
                    WHERE success AND version IS NOT NULL ORDER BY installed_rank
                    """, String.class));
            assertUploadUnavailable(((ServletWebServerApplicationContext) context).getWebServer().getPort(), raw);
            jdbc.execute(Files.readString(Path.of("../tests/sql/session07_import_negative.sql")));
            assertJournalCounts(jdbc, 0, 0);

            jdbc.update("INSERT INTO resolve.tenants (tenant_id, tenant_key) VALUES (?, ?)", TENANT, "session08");
            try (var executor = Executors.newFixedThreadPool(2)) {
                var start = new CountDownLatch(1);
                var first = executor.submit(() -> importAfter(start, service, raw));
                var second = executor.submit(() -> importAfter(start, service, raw));
                start.countDown();
                var created = first.get(10, TimeUnit.SECONDS);
                var repeated = second.get(10, TimeUnit.SECONDS);
                assertEquals(created.importBatchId(), repeated.importBatchId());
                assertNotEquals(created.replayed(), repeated.replayed());
                assertEquals(2, repeated.stagedRecordCount());
            }
            assertJournalCounts(jdbc, 1, 2);
            assertEquals("[\"55555555-5555-4555-8555-555555555555\"]", jdbc.queryForObject("""
                    SELECT source_log_ids::text FROM resolve.source_import_records WHERE source_finding_id = ?
                    """, String.class, UUID.fromString("33333333-3333-4333-8333-333333333333")));
            assertThrows(IllegalStateException.class,
                    () -> service.importValidatedInternal(TENANT, ISSUER, raw.replace("CRITICAL", "HIGH")));
            assertJournalCounts(jdbc, 1, 2);

            jdbc.execute("""
                    ALTER TABLE resolve.source_import_records ADD CONSTRAINT session08_fixture_failure
                    CHECK (source_finding_id <> '99999999-9999-4999-8999-999999999999'::uuid)
                    """);
            String failing = raw.replace("22222222-2222-4222-8222-222222222222",
                    "88888888-8888-4888-8888-888888888888")
                    .replace("44444444-4444-4444-8444-444444444444", "99999999-9999-4999-8999-999999999999");
            assertThrows(DataIntegrityViolationException.class,
                    () -> service.importValidatedInternal(TENANT, ISSUER, failing));
            assertJournalCounts(jdbc, 1, 2);
        }
    }

    private static ImportResult importAfter(CountDownLatch start, TaskImportService service, String raw)
            throws InterruptedException {
        start.await();
        return service.importValidatedInternal(TENANT, ISSUER, raw);
    }

    private static void assertUploadUnavailable(int port, String raw) throws Exception {
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/imports"))
                    .timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(raw))
                    .build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(401, response.statusCode());
            assertTrue(!response.body().contains("33333333-3333-4333-8333-333333333333"));
        }
    }

    private static void assertJournalCounts(JdbcTemplate jdbc, int batches, int records) {
        assertEquals(batches, jdbc.queryForObject("SELECT count(*) FROM resolve.import_batches", Integer.class));
        assertEquals(batches, jdbc.queryForObject("SELECT count(*) FROM resolve.source_import_payloads", Integer.class));
        assertEquals(records, jdbc.queryForObject("SELECT count(*) FROM resolve.source_import_records", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM resolve.tickets", Integer.class));
    }
}
