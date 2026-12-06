package io.muzoo.ssc.resolve.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.resolve.ResolveApplication;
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

@EnabledIfEnvironmentVariable(named = "RESOLVE_TEST_SESSION21_RESTORED_URL",
        matches = "jdbc:postgresql://127[.]0[.]0[.]1:[0-9]+/resolve_test_session21_[a-z0-9]+")
class Session21RestoreDatabaseTest {
    @Test
    void recoveredDatabaseStartsAndRetainsVerifiedRemediation() throws Exception {
        String jdbcUrl = System.getenv("RESOLVE_TEST_SESSION21_RESTORED_URL");
        assertTrue(!jdbcUrl.equals(System.getenv("RESOLVE_TEST_SESSION21_URL")));
        try (var app = (ServletWebServerApplicationContext) SpringApplication.run(ResolveApplication.class,
                "--spring.datasource.url=" + jdbcUrl, "--spring.datasource.username=resolve_test",
                "--spring.datasource.password=" + System.getenv("RESOLVE_TEST_SESSION21_PASSWORD"),
                "--APP_SESSION_SECRET=" + UUID.randomUUID(), "--APP_CORS_ORIGINS=http://127.0.0.1",
                "--server.address=127.0.0.1", "--server.port=0");
                var client = HttpClient.newHttpClient()) {
            var jdbc = app.getBean(JdbcTemplate.class);
            assertEquals(21, jdbc.queryForObject("""
                    SELECT count(*) FROM resolve.flyway_schema_history WHERE success AND version IS NOT NULL
                    """, Integer.class));
            assertEquals(List.of("RESOLVED:33333333-3333-4333-8333-333333333333:ev_fix_21:ev_retest_21"),
                    jdbc.queryForList("""
                            SELECT t.state || ':' || t.source_finding_id || ':' || r.evidence_ref || ':' || v.evidence_ref
                            FROM resolve.tickets t
                            JOIN resolve.retest_requests r USING (tenant_id, ticket_id)
                            JOIN resolve.verifications v USING (tenant_id, ticket_id, request_id)
                            JOIN resolve.assets a USING (tenant_id, asset_id)
                            JOIN resolve.sla_history s USING (tenant_id, ticket_id)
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
