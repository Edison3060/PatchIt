package io.muzoo.ssc.patchit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.patchit.PatchItApplication;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_SESSION21_RESTORED_URL",
        matches = "jdbc:postgresql://127[.]0[.]0[.]1:[0-9]+/patchit_test_session21_[a-z0-9]+")
class Session21RestoreDatabaseTest {
    @Test
    void recoveredDatabaseStartsAndRetainsVerifiedRemediation() throws Exception {
        String jdbcUrl = System.getenv("PATCHIT_TEST_SESSION21_RESTORED_URL");
        assertTrue(!jdbcUrl.equals(System.getenv("PATCHIT_TEST_SESSION21_URL")));
        try (var app = (ServletWebServerApplicationContext) SpringApplication.run(PatchItApplication.class,
                "--spring.datasource.url=" + jdbcUrl, "--spring.datasource.username=patchit_test",
                "--spring.datasource.password=" + System.getenv("PATCHIT_TEST_SESSION21_PASSWORD"),
                "--APP_SESSION_SECRET=" + UUID.randomUUID(), "--APP_CORS_ORIGINS=http://127.0.0.1",
                "--server.address=127.0.0.1", "--server.port=0");
                var client = HttpClient.newHttpClient()) {
            var jdbc = app.getBean(JdbcTemplate.class);
            assertEquals(21, jdbc.queryForObject("""
                    SELECT count(*) FROM patchit.flyway_schema_history WHERE success AND version IS NOT NULL
                    """, Integer.class));
            assertEquals(List.of("RESOLVED:33333333-3333-4333-8333-333333333333:ev_fix_21:ev_retest_21"),
                    jdbc.queryForList("""
                            SELECT t.state || ':' || t.source_finding_id || ':' || r.evidence_ref || ':' || v.evidence_ref
                            FROM patchit.tickets t
                            JOIN patchit.retest_requests r USING (tenant_id, ticket_id)
                            JOIN patchit.verifications v USING (tenant_id, ticket_id, request_id)
                            JOIN patchit.assets a USING (tenant_id, asset_id)
                            JOIN patchit.sla_history s USING (tenant_id, ticket_id)
                            WHERE v.outcome = 'PASSED' AND s.kind = 'RESOLVED'
                            """, String.class));
            var response = client.send(HttpRequest.newBuilder(URI.create(
                    "http://127.0.0.1:" + app.getWebServer().getPort() + "/actuator/health"))
                    .timeout(Duration.ofSeconds(10)).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode());
            assertEquals("UP", JsonMapper.builder().build().readTree(response.body()).get("status").asString());
        }
    }
}
