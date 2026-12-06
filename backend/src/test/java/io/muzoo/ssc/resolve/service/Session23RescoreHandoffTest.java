package io.muzoo.ssc.resolve.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.resolve.ResolveApplication;
import io.muzoo.ssc.resolve.domain.AssetFindingLink.SourceRevision;
import io.muzoo.ssc.resolve.domain.Ticket.CreationOutcome;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "RESOLVE_TEST_SESSION23_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/resolve_test_session23_[a-z0-9]+")
@ExtendWith(OutputCaptureExtension.class)
class Session23RescoreHandoffTest {
    private static final UUID TENANT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID EXPORT = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID FINDING = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID LOG = UUID.fromString("44444444-4444-4444-8444-444444444444");
    private static final String ISSUER = "rescore-synthetic";
    private static final String USER = "resolve_test";

    @Test
    void journalsProjectedBytesAndCreatesOneTicketPerReviewedAsset(CapturedOutput log) throws Exception {
        String url = System.getenv("RESOLVE_TEST_SESSION23_URL");
        String password = System.getenv().getOrDefault("RESOLVE_TEST_SESSION23_PASSWORD", "resolve_test");
        try (var connection = DriverManager.getConnection(url, USER, password);
                var statement = connection.createStatement();
                var rows = statement.executeQuery("SELECT to_regnamespace('resolve') IS NULL")) {
            assertTrue(rows.next() && rows.getBoolean(1), "Database must be fresh and disposable");
        }
        String raw = Files.readString(Path.of("../fixtures/session23/rescore-legacy-projected.json"));
        try (var context = SpringApplication.run(ResolveApplication.class,
                "--spring.datasource.url=" + url, "--spring.datasource.username=" + USER,
                "--spring.datasource.password=" + password, "--APP_SESSION_SECRET=" + UUID.randomUUID(),
                "--APP_CORS_ORIGINS=http://127.0.0.1", "--server.address=127.0.0.1", "--server.port=0",
                "--resolve.import.internal-enabled=true", "--resolve.asset-management.internal-enabled=true",
                "--resolve.ticket-workflow.internal-enabled=true",
                "--logging.level.io.muzoo.ssc.resolve.service.TaskImportService=DEBUG")) {
            var jdbc = context.getBean(JdbcTemplate.class);
            var importer = context.getBean(TaskImportService.class);
            var assets = context.getBean(AssetIdentityService.class);
            var links = context.getBean(AssetFindingService.class);
            var tickets = context.getBean(TicketCreationService.class);
            var admin = administrator(jdbc, TENANT);
            var result = importer.importValidatedInternal(TENANT, ISSUER, raw);
            assertEquals(TENANT, result.tenantId());
            assertEquals(ISSUER, result.sourceIssuer());
            assertEquals(EXPORT, result.exportId());
            assertEquals("PENDING_ASSET_REVIEW", result.status());
            assertEquals(2, result.stagedRecordCount());
            assertFalse(result.replayed());
            assertEquals(0, count(jdbc, "tickets"));
            assertEquals(raw, jdbc.queryForObject("""
                    SELECT raw_payload FROM resolve.source_import_payloads
                    WHERE tenant_id = ? AND import_batch_id = ?
                    """, String.class, TENANT, result.importBatchId()));
            UUID firstTicket = null;
            for (String label : List.of("server-a", "server-b")) {
                String assetRef = "synthetic:" + label;
                var asset = assets.create(admin, label, label, "test");
                var source = new SourceRevision(result.importBatchId(), FINDING, assetRef);
                var link = links.associate(admin, asset.assetId(), source);
                assertEquals(EXPORT, link.exportId());
                assertEquals(FINDING, link.sourceFindingId());
                assertEquals(List.of(LOG), link.sourceLogIds());
                assertEquals(assetRef, link.assetRef());
                var ticket = tickets.create(admin, asset.assetId(), source);
                assertEquals(CreationOutcome.CREATED, ticket.outcome());
                assertEquals(admin.principalId(), ticket.assigneePrincipalId());
                assertEquals(FINDING, ticket.sourceFindingId());
                assertEquals(ISSUER, ticket.sourceIssuer());
                assertEquals(assetRef, ticket.assetRef());
                assertNotEquals(firstTicket, ticket.ticketId());
                firstTicket = ticket.ticketId();
                var repeated = tickets.create(admin, asset.assetId(), source);
                assertEquals(CreationOutcome.REPLAYED, repeated.outcome());
                assertEquals(ticket.ticketId(), repeated.ticketId());
            }
            var replay = importer.importValidatedInternal(TENANT, ISSUER, raw);
            assertTrue(replay.replayed());
            assertEquals(result.importBatchId(), replay.importBatchId());
            assertEquals(1, count(jdbc, "import_batches"));
            assertEquals(1, count(jdbc, "source_import_payloads"));
            assertEquals(2, count(jdbc, "source_import_records"));
            assertEquals(2, count(jdbc, "asset_finding_links"));
            assertEquals(2, count(jdbc, "tickets"));
            assertEquals(2, jdbc.queryForObject("""
                    SELECT count(*) FROM resolve.audit_events
                    WHERE tenant_id = ? AND event_type = 'TICKET_CREATED'
                    """, Integer.class, TENANT));
            assertEquals(List.of("synthetic:server-a", "synthetic:server-b"), jdbc.queryForList("""
                    SELECT asset_ref FROM resolve.source_import_records
                    WHERE tenant_id = ? AND source_finding_id = ? AND due_at = ?
                    ORDER BY asset_ref
                    """, String.class, TENANT, FINDING, OffsetDateTime.parse("2026-12-01T12:00:00Z")));
            verifyRejectedInputs(jdbc, importer, raw, log);
            verifyBoundedImport(jdbc, importer);
        }
    }

    private static void verifyBoundedImport(JdbcTemplate jdbc, TaskImportService importer) {
        int taskCount = 250;
        UUID tenant = UUID.randomUUID();
        UUID export = UUID.randomUUID();
        administrator(jdbc, tenant);
        var tasks = new ArrayList<String>(taskCount);
        for (int index = 0; index < taskCount; index++) {
            UUID finding = new UUID(0x4000L, Long.MIN_VALUE + index);
            tasks.add("""
                    {"sourceFindingId":"%s","sourceLogIds":["%s"],"assetRef":"synthetic:bulk-%d",
                     "cvssVector":"CVSS:3.1/AV:N/AC:L/PR:N/UI:N/S:U/C:H/I:H/A:H","cvssScore":9.8,
                     "severity":"CRITICAL","dueAt":"2026-12-01T12:00:00Z"}
                    """.formatted(finding, LOG, index));
        }
        String inventory = """
                {"schemaVersion":"resolve-rescore/0","sourceApp":"Rescore","producerNamespace":"%s",
                 "tenantId":"%s","exportId":"%s","tasks":[%s]}
                """.formatted(ISSUER, tenant, export, String.join(",", tasks));
        var imported = assertTimeout(Duration.ofSeconds(30),
                () -> importer.importValidatedInternal(tenant, ISSUER, inventory));
        assertEquals(taskCount, imported.stagedRecordCount());
        assertFalse(imported.replayed());
        var replay = importer.importValidatedInternal(tenant, ISSUER, inventory);
        assertTrue(replay.replayed());
        assertEquals(imported.importBatchId(), replay.importBatchId());
        assertEquals(taskCount, jdbc.queryForObject("""
                SELECT count(*) FROM resolve.source_import_records
                WHERE tenant_id = ? AND import_batch_id = ?
                """, Integer.class, tenant, imported.importBatchId()));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM resolve.tickets WHERE tenant_id = ?",
                Integer.class, tenant));
    }

    private static void verifyRejectedInputs(JdbcTemplate jdbc, TaskImportService importer, String raw,
            CapturedOutput output) throws Exception {
        UUID foreignTenant = UUID.randomUUID();
        administrator(jdbc, foreignTenant);
        String nativeFixture = Files.readString(Path.of("../fixtures/session23/rescore-native-synthetic.json"));
        String before = fingerprint(jdbc);
        assertEquals("Unsupported import contract", assertThrows(IllegalArgumentException.class,
                () -> importer.importValidatedInternal(TENANT, ISSUER,
                        raw.replace("resolve-rescore/0", "resolve-rescore/99"))).getMessage());
        assertEquals("Unsupported import contract", assertThrows(IllegalArgumentException.class,
                () -> importer.importValidatedInternal(TENANT, ISSUER,
                        raw.replace("\"sourceApp\":\"Rescore\"", "\"sourceApp\":\"Unknown\""))).getMessage());
        assertEquals("Unexpected JSON object shape", assertThrows(IllegalArgumentException.class,
                () -> importer.importValidatedInternal(TENANT, ISSUER,
                        raw.replace("\"tasks\":", "\"unexpectedField\":"))).getMessage());
        assertEquals("Unexpected end of JSON", assertThrows(IllegalArgumentException.class,
                () -> importer.importValidatedInternal(TENANT, ISSUER, "[")).getMessage());
        assertEquals("Untrusted import issuer", assertThrows(SecurityException.class,
                () -> importer.importValidatedInternal(TENANT, "unbound-issuer", raw)).getMessage());
        assertEquals("Import tenant does not match authorized context", assertThrows(SecurityException.class,
                () -> importer.importValidatedInternal(foreignTenant, ISSUER, raw)).getMessage());
        assertEquals("Conflicting source export requires review", assertThrows(IllegalStateException.class,
                () -> importer.importValidatedInternal(TENANT, ISSUER,
                        raw.replace("2026-12-01T12:00:00Z", "2026-12-02T12:00:00Z"))).getMessage());
        assertEquals(before, fingerprint(jdbc));
        assertTrue(output.getAll().contains("IMPORT_VALIDATION_REJECTED"));
        assertFalse(output.getAll().contains(FINDING.toString()));
        assertFalse(output.getAll().contains("unbound-issuer"));
    }

    private static String fingerprint(JdbcTemplate jdbc) {
        return jdbc.queryForObject("""
                SELECT md5(concat(
                    (SELECT jsonb_agg(b ORDER BY tenant_id, import_batch_id) FROM resolve.import_batches b),
                    (SELECT jsonb_agg(p ORDER BY tenant_id, import_batch_id) FROM resolve.source_import_payloads p),
                    (SELECT jsonb_agg(r ORDER BY tenant_id, import_batch_id, source_finding_id, asset_ref)
                        FROM resolve.source_import_records r),
                    (SELECT jsonb_agg(l ORDER BY tenant_id, asset_id, import_batch_id, source_finding_id)
                        FROM resolve.asset_finding_links l),
                    (SELECT jsonb_agg(t ORDER BY tenant_id, ticket_id) FROM resolve.tickets t),
                    (SELECT jsonb_agg(e ORDER BY tenant_id, event_id) FROM resolve.audit_events e)))
                """, String.class);
    }

    private static SessionPrincipal administrator(JdbcTemplate jdbc, UUID tenant) {
        UUID principal = UUID.randomUUID();
        String login = principal.toString();
        String hash = "$2a$10$" + "x".repeat(53);
        jdbc.update("INSERT INTO resolve.tenants (tenant_id, tenant_key) VALUES (?, ?)", tenant, tenant.toString());
        jdbc.update("INSERT INTO resolve.principals (principal_id, login_name, password_hash) VALUES (?, ?, ?)",
                principal, login, hash);
        jdbc.update("""
                INSERT INTO resolve.memberships (tenant_id, principal_id, role, active)
                VALUES (?, ?, 'ADMINISTRATOR', true)
                """, tenant, principal);
        return new SessionPrincipal(principal, tenant, login, hash, TenantRole.ADMINISTRATOR);
    }

    private static int count(JdbcTemplate jdbc, String table) {
        return jdbc.queryForObject("SELECT count(*) FROM resolve." + table + " WHERE tenant_id = ?",
                Integer.class, TENANT);
    }
}
