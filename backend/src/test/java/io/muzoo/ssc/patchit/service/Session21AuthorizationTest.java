package io.muzoo.ssc.patchit.service;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.micrometer.core.instrument.MeterRegistry;
import io.muzoo.ssc.patchit.PatchItApplication;
import io.muzoo.ssc.patchit.domain.AssetFindingLink.SourceRevision;
import io.muzoo.ssc.patchit.domain.RetestRequest;
import io.muzoo.ssc.patchit.domain.Verification;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.MethodOrderer.OrderAnnotation;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_SESSION21_URL",
        matches = "jdbc:postgresql://127[.]0[.]0[.]1:[0-9]+/patchit_test_session21_[a-z0-9]+")
@ExtendWith(OutputCaptureExtension.class)
@TestMethodOrder(OrderAnnotation.class)
class Session21AuthorizationTest {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final UUID FINDING = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final String ISSUER = "judgeit.provisional";
    private static final String EXPORT = "/api/posture/export?month=2025-02";
    private static final String DB_USER = "patchit_test";

    @Test
    @Order(1)
    void localHttpControlsAndInternalEvidenceUseTheSameTenantBoundary(CapturedOutput log) throws Exception {
        var fresh = new JdbcTemplate(new DriverManagerDataSource(url(), DB_USER, password()));
        assertEquals(Boolean.TRUE, fresh.queryForObject(
                "SELECT to_regnamespace('patchit') IS NULL", Boolean.class));
        try (var app = start(); var client = HttpClient.newHttpClient()) {
            var jdbc = app.getBean(JdbcTemplate.class);
            String secret = UUID.randomUUID().toString();
            String hash = app.getBean(PasswordEncoder.class).encode(secret);
            var local = seed(app, hash);
            var other = seed(app, hash);
            var verifier = member(jdbc, local.admin().tenantId(), hash, TenantRole.VERIFIER);
            var reader = member(jdbc, local.admin().tenantId(), hash, TenantRole.TEAM_MEMBER);
            String adminCookie = login(client, app, local.admin(), secret);
            String readerCookie = login(client, app, reader, secret);
            var csrf = JSON.readTree(get(client, app, "/api/auth/csrf", adminCookie).body());

            String ticket = "/api/tickets/" + local.ticketId();
            var asset = get(client, app, "/api/assets/" + local.assetId(), readerCookie);
            assertEquals(200, asset.statusCode());
            assertEquals(local.assetId().toString(), JSON.readTree(asset.body()).get("assetId").asString());
            var detail = get(client, app, ticket, readerCookie);
            assertEquals(200, detail.statusCode());
            assertEquals(local.assetId().toString(), JSON.readTree(detail.body()).get("assetId").asString());

            String beforeTicketRead = fingerprint(jdbc);
            var scoped = get(client, app, ticket + "/detail", adminCookie);
            assertEquals(200, scoped.statusCode());
            assertEquals(FINDING.toString(), JSON.readTree(scoped.body()).get("ticket").get("sourceFindingId").asString());
            assertEquals(beforeTicketRead, fingerprint(jdbc));
            var complete = app.getBean(MeterRegistry.class).get(TelemetryService.METRIC)
                    .tags("operation", "detail", "result", "complete").counter();
            String trace = scoped.headers().firstValue(TelemetryService.TRACE_HEADER).orElseThrow();
            assertEquals(trace, UUID.fromString(trace).toString());
            await().atMost(Duration.ofSeconds(3)).untilAsserted(() -> {
                assertEquals(1.0, complete.count());
                assertTrue(log.getOut().contains("ticket_http operation=detail result=complete trace=" + trace));
            });

            var report = get(client, app, EXPORT, adminCookie);
            assertEquals(200, report.statusCode());
            var metrics = JSON.readTree(report.body());
            assertEquals(local.admin().tenantId().toString(), metrics.get("tenantId").asString());
            assertFalse(report.body().contains(other.admin().tenantId().toString()));
            emptyResponse(404, get(client, app, EXPORT, readerCookie));
            String before = fingerprint(jdbc);

            String callerTrace = "synthetic-caller-trace-22";
            String evidenceMarker = "synthetic-evidence-marker-22";
            var denial = client.send(request(app,
                    "/api/tickets/" + other.ticketId() + "/detail?probe=" + evidenceMarker, adminCookie)
                    .header(TelemetryService.TRACE_HEADER, callerTrace).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            emptyResponse(404, denial);
            String denialTrace = denial.headers().firstValue(TelemetryService.TRACE_HEADER).orElseThrow();
            assertEquals(denialTrace, UUID.fromString(denialTrace).toString());
            var rejected = app.getBean(MeterRegistry.class).get(TelemetryService.METRIC)
                    .tags("operation", "detail", "result", "rejected").counter();
            await().atMost(Duration.ofSeconds(3)).untilAsserted(() -> {
                assertEquals(1.0, rejected.count());
                assertTrue(log.getAll().contains("ticket_http operation=detail result=rejected trace=" + denialTrace));
            });
            String telemetryLog = String.join("\n", log.getAll().lines()
                    .filter(line -> line.contains("ticket_http")).toList());
            for (String sensitive : new String[]{callerTrace, evidenceMarker, adminCookie, secret,
                    other.ticketId().toString(), local.admin().tenantId().toString(), FINDING.toString()}) {
                assertFalse(telemetryLog.contains(sensitive));
            }
            emptyResponse(404, get(client, app, "/api/tickets/" + UUID.randomUUID() + "/detail", adminCookie));
            var hiddenAsset = get(client, app, "/api/assets/" + other.assetId(), adminCookie);
            assertEquals(get(client, app, "/api/assets/" + UUID.randomUUID(), adminCookie).statusCode(),
                    hiddenAsset.statusCode());
            assertTrue(hiddenAsset.statusCode() == 403 || hiddenAsset.statusCode() == 404);
            assertFalse(hiddenAsset.body().contains(other.assetId().toString()));
            assertEquals(403, command(client, app, ticket + "/start", adminCookie, null,
                    "application/x-www-form-urlencoded", startForm()).statusCode());
            emptyResponse(413, command(client, app, ticket + "/start", adminCookie, csrf,
                    "application/x-www-form-urlencoded", "x".repeat(4097)));
            assertEquals(403, command(client, app, "/api/import/remediation-tasks", adminCookie, csrf,
                    "application/json", fixture(local.admin().tenantId())).statusCode());
            assertEquals(403, get(client, app, "/api/import/evidence", adminCookie).statusCode());
            assertEquals(before, fingerprint(jdbc));

            emptyResponse(204, command(client, app, ticket + "/start", adminCookie, csrf,
                    "application/x-www-form-urlencoded", startForm()));
            assertEquals("IN_PROGRESS", state(jdbc, local));
            assertEquals(1, jdbc.queryForObject("""
                    SELECT count(*) FROM patchit.audit_events
                    WHERE tenant_id = ? AND ticket_id = ? AND event_type = 'TICKET_STATE_CHANGED'
                    """, Integer.class, local.admin().tenantId(), local.ticketId()));
            assertEquals("TRIAGE", state(jdbc, other));

            var importer = app.getBean(TaskImportService.class);
            String started = fingerprint(jdbc);
            assertThrows(SecurityException.class, () -> importer.importValidatedInternal(
                    local.admin().tenantId(), ISSUER, fixture(other.admin().tenantId())));
            assertThrows(IllegalArgumentException.class, () -> importer.importValidatedInternal(
                    local.admin().tenantId(), ISSUER, "{invalid"));
            assertEquals(started, fingerprint(jdbc));
            assertTrue(log.getAll().contains("IMPORT_VALIDATION_REJECTED"));

            var retest = new RetestService(jdbc, app.getBean(ActiveMembership.class),
                    app.getBean(TransactionTemplate.class));
            var submitted = retest.submit(local.admin(), local.ticketId(),
                    new RetestRequest.Command(RetestRequest.VERSION, UUID.randomUUID(), 1L,
                            verifier.principalId(), "ev_fix_21")).request();
            var verdict = new Verification.Command(Verification.VERSION, UUID.randomUUID(), submitted.requestId(),
                    submitted.revision(), Verification.Method.RETEST_REPORT, submitted.submittedAt(),
                    Verification.Outcome.PASSED, "ev_retest_21", Verification.POLICY_VERSION);
            String awaitingRetest = fingerprint(jdbc);
            assertThrows(SecurityException.class, () -> retest.recordVerification(reader, local.ticketId(), verdict));
            assertEquals(awaitingRetest, fingerprint(jdbc));
            assertTrue(log.getAll().contains("Retest denied: RESOURCE_UNAVAILABLE"));
            retest.recordVerification(verifier, local.ticketId(), verdict);
            assertEquals("RESOLVED", state(jdbc, local));
            jdbc.update("""
                    INSERT INTO patchit.sla_history (tenant_id, ticket_id, event_id, actor_id, kind, recorded_at)
                    VALUES (?, ?, ?, ?, 'RESOLVED', ?::timestamptz)
                    """, local.admin().tenantId(), local.ticketId(), UUID.randomUUID(), verifier.principalId(),
                    submitted.submittedAt().toString());
            jdbc.update("UPDATE patchit.memberships SET role = 'TEAM_MEMBER' WHERE tenant_id = ? AND principal_id = ?",
                    local.admin().tenantId(), local.admin().principalId());
            emptyResponse(404, get(client, app, EXPORT, adminCookie));
        }
    }

    @Test
    @Order(2)
    void loopbackRequestBudgetHasAnObservableBoundary() throws Exception {
        try (var app = start(); var client = HttpClient.newHttpClient()) {
            for (int request = 0; request < 30; request++) {
                assertEquals(200, get(client, app, "/api/auth/csrf", null).statusCode());
            }
            var rejected = get(client, app, "/api/auth/csrf", null);
            emptyResponse(429, rejected);
            assertEquals("60", rejected.headers().firstValue("Retry-After").orElseThrow());
        }
    }

    private static Sample seed(ServletWebServerApplicationContext app, String hash) throws Exception {
        var jdbc = app.getBean(JdbcTemplate.class);
        UUID tenant = UUID.randomUUID();
        jdbc.update("INSERT INTO patchit.tenants (tenant_id, tenant_key) VALUES (?, ?)", tenant, tenant.toString());
        var admin = member(jdbc, tenant, hash, TenantRole.ADMINISTRATOR);
        var asset = app.getBean(AssetIdentityService.class).create(admin,
                "inventory:" + UUID.randomUUID(), "Synthetic authorization asset", "test");
        var importer = app.getBean(TaskImportService.class);
        String payload = fixture(tenant);
        var imported = importer.importValidatedInternal(tenant, ISSUER, payload);
        assertEquals(imported.importBatchId(), importer.importValidatedInternal(tenant, ISSUER, payload).importBatchId());
        assertEquals(payload, jdbc.queryForObject("""
                SELECT raw_payload FROM patchit.source_import_payloads WHERE tenant_id = ? AND import_batch_id = ?
                """, String.class, tenant, imported.importBatchId()));
        var source = new SourceRevision(imported.importBatchId(), FINDING, "CMDB:asset-001");
        app.getBean(AssetFindingService.class).associate(admin, asset.assetId(), source);
        var ticket = app.getBean(TicketCreationService.class).create(admin, asset.assetId(), source);
        assertEquals(FINDING, jdbc.queryForObject("""
                SELECT source_finding_id FROM patchit.tickets WHERE tenant_id = ? AND ticket_id = ?
                """, UUID.class, tenant, ticket.ticketId()));
        return new Sample(admin, asset.assetId(), ticket.ticketId());
    }

    private static SessionPrincipal member(JdbcTemplate jdbc, UUID tenant, String hash, TenantRole role) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO patchit.principals (principal_id, login_name, password_hash) VALUES (?, ?, ?)",
                id, id.toString(), hash);
        jdbc.update("INSERT INTO patchit.memberships (tenant_id, principal_id, role, active) VALUES (?, ?, ?, true)",
                tenant, id, role.name());
        return new SessionPrincipal(id, tenant, id.toString(), hash, role);
    }

    private static String fixture(UUID tenant) throws Exception {
        return Files.readString(Path.of("../contracts/fixtures/session-13/import-sla-valid.json"))
                .replace("11111111-1111-4111-8111-111111111111", tenant.toString());
    }

    private static String state(JdbcTemplate jdbc, Sample sample) {
        return jdbc.queryForObject("SELECT state FROM patchit.tickets WHERE tenant_id = ? AND ticket_id = ?",
                String.class, sample.admin().tenantId(), sample.ticketId());
    }

    private static String fingerprint(JdbcTemplate jdbc) {
        return jdbc.queryForObject("""
                SELECT md5(concat(
                    (SELECT jsonb_agg(b ORDER BY tenant_id, import_batch_id) FROM patchit.import_batches b),
                    (SELECT jsonb_agg(p ORDER BY tenant_id, import_batch_id) FROM patchit.source_import_payloads p),
                    (SELECT jsonb_agg(r ORDER BY tenant_id, import_batch_id, source_finding_id, asset_ref)
                        FROM patchit.source_import_records r),
                    (SELECT jsonb_agg(t ORDER BY tenant_id, ticket_id) FROM patchit.tickets t),
                    (SELECT jsonb_agg(a ORDER BY tenant_id, event_id) FROM patchit.audit_events a),
                    (SELECT jsonb_agg(v ORDER BY tenant_id, ticket_id, verification_id) FROM patchit.verifications v)))
                """, String.class);
    }

    private static ServletWebServerApplicationContext start() {
        return (ServletWebServerApplicationContext) SpringApplication.run(PatchItApplication.class,
                "--spring.datasource.url=" + url(), "--spring.datasource.username=" + DB_USER,
                "--spring.datasource.password=" + password(), "--APP_SESSION_SECRET=" + UUID.randomUUID(),
                "--APP_CORS_ORIGINS=http://127.0.0.1", "--server.address=127.0.0.1", "--server.port=0",
                "--patchit.asset-management.internal-enabled=true", "--patchit.import.internal-enabled=true",
                "--patchit.ticket-workflow.internal-enabled=true", "--patchit.ticket-preview.enabled=true",
                "--patchit.posture-export.enabled=true",
                "--logging.level.io.muzoo.ssc.patchit.service.TaskImportService=DEBUG",
                "--logging.level.io.muzoo.ssc.patchit.service.RetestService=DEBUG");
    }

    private static String url() {
        return System.getenv("PATCHIT_TEST_SESSION21_URL");
    }

    private static String password() {
        return System.getenv("PATCHIT_TEST_SESSION21_PASSWORD");
    }

    private static String login(HttpClient client, ServletWebServerApplicationContext app, SessionPrincipal actor,
            String secret) throws Exception {
        var response = get(client, app, "/api/auth/csrf", null);
        var csrf = JSON.readTree(response.body());
        var login = command(client, app, "/api/auth/login", cookie(response), csrf,
                "application/x-www-form-urlencoded",
                "username=" + actor.tenantId() + "%2F" + actor.principalId() + "&password=" + secret);
        assertEquals(204, login.statusCode());
        return cookie(login);
    }

    private static String cookie(HttpResponse<String> response) {
        return response.headers().allValues("Set-Cookie").stream().filter(v -> v.startsWith("JSESSIONID="))
                .findFirst().orElseThrow().split(";", 2)[0];
    }

    private static String startForm() {
        return "contractVersion=patchit-ticket-start/0&requestId=" + UUID.randomUUID() + "&expectedRevision=0";
    }

    private static HttpRequest.Builder request(ServletWebServerApplicationContext app, String path, String cookie) {
        var request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + app.getWebServer().getPort() + path)).timeout(Duration.ofSeconds(10));
        if (cookie != null) request.header("Cookie", cookie);
        return request;
    }

    private static HttpResponse<String> get(HttpClient client, ServletWebServerApplicationContext app,
            String path, String cookie) throws Exception {
        return client.send(request(app, path, cookie).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static HttpResponse<String> command(HttpClient client, ServletWebServerApplicationContext app,
            String path, String cookie, JsonNode csrf, String type, String body) throws Exception {
        var request = request(app, path, cookie).header("Content-Type", type);
        if (csrf != null) request.header(csrf.get("headerName").asString(), csrf.get("token").asString());
        return client.send(request.POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static void emptyResponse(int expected, HttpResponse<String> response) {
        assertEquals(expected, response.statusCode());
        assertEquals("", response.body());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
    }

    private record Sample(SessionPrincipal admin, UUID assetId, UUID ticketId) {
    }
}
