package io.muzoo.ssc.patchit.service;

import static org.junit.jupiter.api.Assertions.*;

import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.JdbcTransactionManager;

@EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_POSTURE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/patchit_test_session19_[a-z0-9]+")
class PostureDatabaseTest {
    private static final PosturePopulation.Window FEBRUARY = window("2025-02-01", "2025-03-01");
    private static JdbcTemplate jdbc;
    private static PosturePopulationService population;

    @BeforeAll
    static void migrateFreshDatabase() {
        var dataSource = new DriverManagerDataSource(System.getenv("PATCHIT_TEST_POSTURE_URL"),
                "patchit_test", System.getenv("PATCHIT_TEST_POSTURE_PASSWORD"));
        jdbc = new JdbcTemplate(dataSource);
        assertEquals(Boolean.TRUE, jdbc.queryForObject("SELECT to_regnamespace('patchit') IS NULL", Boolean.class));
        var flyway = Flyway.configure().dataSource(dataSource).schemas("patchit").load();
        assertEquals(19, flyway.migrate().migrationsExecuted);
        flyway.validate();
        population = new PosturePopulationService(jdbc, new ActiveMembership(jdbc),
                new JdbcTransactionManager(dataSource));
    }

    @Test
    void readsCutoffPopulationAndExplicitExclusionsWithoutWriting() {
        var admin = tenant();
        UUID active = asset(admin, true, "2025-01-08");
        UUID retiringAtCutoff = asset(admin, true, "2025-02-07");
        UUID retired = asset(admin, true, "2025-01-09");
        UUID legacy = asset(admin, false, "2025-01-10");
        asset(admin, true, "2025-03-01");
        retire(admin, retiringAtCutoff, "2025-03-01");
        retire(admin, retired, "2025-02-10");
        ticket(admin, active, true, "2025-02-11", "HIGH");
        ticket(admin, active, false, "2025-02-11", "HIGH");
        ticket(admin, retired, false, "2025-02-01", "HIGH");
        ticket(admin, legacy, false, "2025-02-01", "HIGH");
        ticket(admin, active, true, "2025-03-01", "HIGH");
        var other = tenant();
        ticket(other, asset(other, true, "2025-01-08"), true, "2025-02-11", "HIGH");

        String before = fingerprint();
        var result = population.measure(admin, FEBRUARY);
        assertEquals(admin.tenantId(), result.tenantId());
        assertEquals(FEBRUARY.end(), result.sourceDataCutoff());
        assertFalse(result.observedAt().isBefore(FEBRUARY.end()));
        assertEquals(PosturePopulation.Status.POPULATED, result.populationStatus());
        assertEquals(2, result.assetPopulation());
        assertEquals(1, result.ticketPopulation());
        assertEquals(1, result.excludedUnenrolledAssets());
        assertEquals(1, result.excludedRetiredAssets());
        assertEquals(1, result.excludedUnboundTickets());
        assertEquals(2, result.excludedAssetTickets());
        assertEquals(before, fingerprint());
    }

    @Test
    void distinguishesEmptyPopulationAndRejectsOverlappingOrUnfinishedWindows() {
        var empty = tenant();
        String before = fingerprint();
        var result = population.measure(empty, FEBRUARY);
        assertEquals(PosturePopulation.Status.EMPTY_POPULATION, result.populationStatus());
        assertEquals(0, result.assetPopulation());
        assertEquals(0, result.ticketPopulation());
        assertEquals("Expected one complete UTC calendar month",
                assertThrows(IllegalArgumentException.class, () -> window("2025-02-01", "2025-04-01")).getMessage());
        assertThrows(IllegalArgumentException.class, () -> window("2025-02-15", "2025-03-15"));
        assertThrows(IllegalArgumentException.class, () -> window("2025-02-01", "2025-02-01"));
        assertEquals("Posture period has not ended", assertThrows(IllegalArgumentException.class,
                () -> population.measure(empty, window("9998-01-01", "9998-02-01"))).getMessage());
        assertEquals(0, population.measure(empty, window("2025-03-01", "2025-04-01")).assetPopulation());
        assertEquals(before, fingerprint());
    }

    @Test
    void deniesRevokedForeignAndOrdinaryPrincipalsWithSameFailure() {
        var admin = tenant();
        var other = tenant();
        var member = member(admin.tenantId(), TenantRole.TEAM_MEMBER);
        var forged = new SessionPrincipal(admin.principalId(), other.tenantId(), admin.loginId(),
                admin.passwordHash(), TenantRole.ADMINISTRATOR);
        jdbc.update("UPDATE patchit.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                admin.tenantId(), admin.principalId());
        String before = fingerprint();
        for (var actor : java.util.List.of(admin, forged, member)) {
            assertEquals("Resource unavailable",
                    assertThrows(SecurityException.class, () -> population.measure(actor, FEBRUARY)).getMessage());
        }
        assertEquals(before, fingerprint());
    }

    private static PosturePopulation.Window window(String start, String end) {
        return new PosturePopulation.Window(at(start).toInstant(), at(end).toInstant());
    }

    private static OffsetDateTime at(String day) {
        return OffsetDateTime.parse(day + "T00:00:00Z");
    }

    private static SessionPrincipal tenant() {
        UUID tenant = UUID.randomUUID();
        jdbc.update("INSERT INTO patchit.tenants (tenant_id, tenant_key) VALUES (?, ?)", tenant, tenant.toString());
        return member(tenant, TenantRole.ADMINISTRATOR);
    }

    private static SessionPrincipal member(UUID tenant, TenantRole role) {
        UUID principal = UUID.randomUUID();
        String login = principal.toString();
        String hash = "$2a$10$" + "x".repeat(53);
        jdbc.update("INSERT INTO patchit.principals (principal_id, login_name, password_hash) VALUES (?, ?, ?)",
                principal, login, hash);
        jdbc.update("""
                INSERT INTO patchit.memberships (tenant_id, principal_id, role, active) VALUES (?, ?, ?, true)
                """, tenant, principal, role.name());
        return new SessionPrincipal(principal, tenant, login, hash, role);
    }

    private static UUID asset(SessionPrincipal owner, boolean enrolled, String day) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO patchit.assets (tenant_id, asset_id, owner_principal_id, display_label,
                    created_at, updated_at, external_key, environment) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, owner.tenantId(), id, owner.principalId(), id.toString(), at(day), at(day),
                enrolled ? id.toString() : null, enrolled ? "test" : null);
        return id;
    }

    private static void retire(SessionPrincipal admin, UUID asset, String day) {
        jdbc.update("""
                INSERT INTO patchit.asset_retirements (tenant_id, asset_id, retired_by, retired_at, reason)
                VALUES (?, ?, ?, ?, 'synthetic retirement')
                """, admin.tenantId(), asset, admin.principalId(), at(day));
    }

    private static UUID ticket(SessionPrincipal admin, UUID asset, boolean bound, String day, String severity) {
        UUID batch = UUID.randomUUID();
        UUID finding = UUID.randomUUID();
        UUID export = UUID.randomUUID();
        UUID tenant = admin.tenantId();
        UUID ticket = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO patchit.import_batches (tenant_id, import_batch_id, source_export_id, source_issuer,
                    source_schema_version, imported_at) VALUES (?, ?, ?, 'judgeit.test', 'test/0', ?)
                """, tenant, batch, export, at(day));
        if (bound) {
            jdbc.update("""
                    INSERT INTO patchit.source_import_payloads (tenant_id, import_batch_id, source_export_id,
                        source_issuer, source_schema_version, payload_sha256, raw_payload, record_count,
                        status, received_at)
                    VALUES (?, ?, ?, 'judgeit.test', 'test/0', repeat('a',64), '{}', 1, 'PENDING_ASSET_REVIEW', ?)
                    """, tenant, batch, export, at(day));
            jdbc.update("""
                    INSERT INTO patchit.source_import_records (tenant_id, import_batch_id, source_issuer,
                        source_finding_id, asset_ref, source_log_ids, record_sha256, cvss_vector, cvss_score, severity,
                        due_at, received_at)
                    VALUES (?, ?, 'judgeit.test', ?, 'asset', '[]', repeat('b',64), 'synthetic', 5, ?, ?, ?)
                    """, tenant, batch, finding, severity, at(day).plusDays(3), at(day));
            jdbc.update("""
                    INSERT INTO patchit.asset_finding_links (tenant_id, asset_id, import_batch_id, source_finding_id,
                        asset_ref, reviewed_by, reviewed_at) VALUES (?, ?, ?, ?, 'asset', ?, ?)
                    """, tenant, asset, batch, finding, admin.principalId(), at(day));
        }
        jdbc.update("""
                INSERT INTO patchit.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_finding_id,
                    source_issuer, created_at, binding_asset_ref, assignee_principal_id)
                VALUES (?, ?, ?, ?, ?, 'judgeit.test', ?, ?, ?)
                """, tenant, ticket, asset, batch, finding, at(day), bound ? "asset" : null,
                bound ? admin.principalId() : null);
        return ticket;
    }

    private static String fingerprint() {
        return jdbc.queryForObject("""
                SELECT md5(concat(
                    (SELECT jsonb_agg(t ORDER BY tenant_id, ticket_id) FROM patchit.tickets t),
                    (SELECT jsonb_agg(e ORDER BY tenant_id, event_id) FROM patchit.audit_events e),
                    (SELECT jsonb_agg(s ORDER BY tenant_id, event_id) FROM patchit.sla_history s),
                    (SELECT jsonb_agg(r ORDER BY tenant_id, acceptance_id) FROM patchit.risk_acceptances r)))
                """, String.class);
    }
}
