package io.muzoo.ssc.patchit.service;

import static org.junit.jupiter.api.Assertions.*;

import io.muzoo.ssc.patchit.PatchItApplication;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.crypto.password.PasswordEncoder;
import tools.jackson.databind.json.JsonMapper;

class PostureExportValidationTest {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private static final String DOWNLOAD = "/api/posture/export";

    @Test
    void rejectsInconsistentSeverityAndAnEmptyPeriodBeforeEncoding() {
        Instant start = Instant.parse("2025-02-01T00:00:00Z");
        Instant end = Instant.parse("2025-03-01T00:00:00Z");
        assertThrows(IllegalArgumentException.class, () -> new PosturePopulation.Window(start, start));
        var window = new PosturePopulation.Window(start, end);
        var population = new PosturePopulation(UUID.randomUUID(), window, end, 1, 1, 0, 0, 0, 0);
        assertThrows(IllegalArgumentException.class, () -> PostureExportService.encode(
                new PostureAggregationService.Metrics(population, 1, 0, 0, 0, 0, 0, 0, 0, null,
                        new PostureAggregationService.SeverityCounts(0, 0, 0, 0, 0))));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_DOWNLOAD_URL",
            matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/patchit_test_session20_[a-z0-9]+")
    void localhostDownloadEnforcesFeatureFlagLiveRoleAndTenantScope() throws Exception {
        UUID local = UUID.randomUUID();
        UUID foreign = UUID.randomUUID();
        UUID admin = UUID.randomUUID();
        UUID member = UUID.randomUUID();
        String password = UUID.randomUUID().toString();

        var fresh = new JdbcTemplate(new DriverManagerDataSource(System.getenv("PATCHIT_TEST_DOWNLOAD_URL"),
                "patchit_test", System.getenv("PATCHIT_TEST_POSTURE_PASSWORD")));
        assertEquals(Boolean.TRUE, fresh.queryForObject("SELECT to_regnamespace('patchit') IS NULL", Boolean.class));
        try (var app = start(false); var client = HttpClient.newHttpClient()) {
            var jdbc = app.getBean(JdbcTemplate.class);
            for (UUID tenant : new UUID[]{local, foreign}) {
                jdbc.update("INSERT INTO patchit.tenants (tenant_id, tenant_key) VALUES (?, ?)",
                        tenant, tenant.toString());
            }
            String hash = app.getBean(PasswordEncoder.class).encode(password);
            insertUser(jdbc, local, admin, hash, "ADMINISTRATOR");
            insertUser(jdbc, local, member, hash, "TEAM_MEMBER");
            UUID foreignAdmin = UUID.randomUUID();
            insertUser(jdbc, foreign, foreignAdmin, hash, "ADMINISTRATOR");
            UUID asset = UUID.randomUUID();
            jdbc.update("""
                    INSERT INTO patchit.assets (tenant_id, asset_id, owner_principal_id, display_label,
                        created_at, updated_at, external_key, environment)
                    VALUES (?, ?, ?, 'foreign-synthetic', '2025-01-01', '2025-01-01', 'asset-01', 'test')
                    """, foreign, asset, foreignAdmin);
            assertEmpty(404, get(client, app, DOWNLOAD + "?month=2025-02", login(client, app, local, admin, password)));
        }

        try (var app = start(true); var client = HttpClient.newHttpClient()) {
            var jdbc = app.getBean(JdbcTemplate.class);
            String before = reportState(jdbc);
            assertEquals(401, get(client, app, DOWNLOAD + "?month=2025-02", null).statusCode());
            String cookie = login(client, app, local, admin, password);
            String path = DOWNLOAD + "?month=2025-02";
            var result = get(client, app, path + "&tenantId=" + foreign, cookie);
            assertEquals(200, result.statusCode());
            assertEquals("application/json", result.headers().firstValue("Content-Type").orElseThrow());
            assertEquals("attachment; filename=\"posture-metrics.json\"",
                    result.headers().firstValue("Content-Disposition").orElseThrow());
            assertEquals("no-store", result.headers().firstValue("Cache-Control").orElseThrow());
            var json = JSON.readTree(result.body());
            assertEquals(local.toString(), json.get("tenantId").textValue());
            assertEquals(0L, json.at("/denominator/eligibleAssets").longValue());
            assertTrue(json.at("/summary/meanVerifiedRemediationSeconds").isNull());
            assertEquals(result.body(), get(client, app, path, cookie).body());
            assertEmpty(400, get(client, app, DOWNLOAD, cookie));
            assertEmpty(400, get(client, app, DOWNLOAD + "?month=9998-01", cookie));
            assertEmpty(404, get(client, app, path, login(client, app, local, member, password)));
            jdbc.update("UPDATE patchit.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                    local, admin);
            assertEmpty(404, get(client, app, path, cookie));
            assertEquals(before, reportState(jdbc));
        }
    }

    private static ServletWebServerApplicationContext start(boolean enabled) {
        var args = new ArrayList<>(List.of(
                "--spring.datasource.url=" + System.getenv("PATCHIT_TEST_DOWNLOAD_URL"),
                "--spring.datasource.username=patchit_test",
                "--spring.datasource.password=" + System.getenv("PATCHIT_TEST_POSTURE_PASSWORD"),
                "--APP_SESSION_SECRET=" + UUID.randomUUID(), "--APP_CORS_ORIGINS=http://127.0.0.1",
                "--server.address=127.0.0.1", "--server.port=0"));
        if (enabled) args.add("--patchit.posture-export.enabled=true");
        return (ServletWebServerApplicationContext) SpringApplication.run(PatchItApplication.class,
                args.toArray(String[]::new));
    }

    private static void insertUser(JdbcTemplate jdbc, UUID tenant, UUID id, String hash, String role) {
        jdbc.update("INSERT INTO patchit.principals (principal_id, login_name, password_hash) VALUES (?, ?, ?)",
                id, id.toString(), hash);
        jdbc.update("INSERT INTO patchit.memberships (tenant_id, principal_id, role, active) VALUES (?, ?, ?, true)",
                tenant, id, role);
    }

    private static String reportState(JdbcTemplate jdbc) {
        return jdbc.queryForObject("""
                SELECT md5(concat(
                    (SELECT jsonb_agg(a ORDER BY tenant_id, asset_id) FROM patchit.assets a),
                    (SELECT jsonb_agg(t ORDER BY tenant_id, ticket_id) FROM patchit.tickets t),
                    (SELECT jsonb_agg(e ORDER BY tenant_id, event_id) FROM patchit.audit_events e)))
                """, String.class);
    }

    private static String login(HttpClient client, ServletWebServerApplicationContext app, UUID tenant,
            UUID principal, String password) throws Exception {
        var response = get(client, app, "/api/auth/csrf", null);
        var csrf = JSON.readTree(response.body());
        var authenticated = client.send(request(app, "/api/auth/login").header("Cookie", sessionCookie(response))
                .header(csrf.get("headerName").textValue(), csrf.get("token").textValue())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(
                        "username=" + tenant + "%2F" + principal + "&password=" + password))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(204, authenticated.statusCode());
        return sessionCookie(authenticated);
    }

    private static String sessionCookie(HttpResponse<String> response) {
        return response.headers().allValues("Set-Cookie").stream().filter(v -> v.startsWith("JSESSIONID="))
                .findFirst().orElseThrow().split(";", 2)[0];
    }

    private static HttpRequest.Builder request(ServletWebServerApplicationContext app, String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + app.getWebServer().getPort() + path)).timeout(Duration.ofSeconds(10));
    }

    private static HttpResponse<String> get(HttpClient client, ServletWebServerApplicationContext app, String path,
            String cookie) throws Exception {
        var request = request(app, path);
        if (cookie != null) request.header("Cookie", cookie);
        return client.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static void assertEmpty(int expected, HttpResponse<String> response) {
        assertEquals(expected, response.statusCode());
        assertEquals("", response.body());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
    }
}
