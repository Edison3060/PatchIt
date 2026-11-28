package io.muzoo.ssc.patchit.service;

import static org.junit.jupiter.api.Assertions.*;

import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.support.JdbcTransactionManager;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_POSTURE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/patchit_test_session19_[a-z0-9]+")
class PostureDatabaseTest {
    private static final PosturePopulation.Window FEBRUARY = window("2025-02-01", "2025-03-01");
    private static JdbcTemplate jdbc;
    private static PosturePopulationService population;
    private static PostureAggregationService aggregation;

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
        aggregation = new PostureAggregationService(population, jdbc);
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

    @Test
    void reconcilesVerifiedClosuresReopeningRiskAndExposureAgainstHandCalculation() throws Exception {
        var admin = tenant(UUID.fromString("10000000-0000-4000-8000-000000000020"));
        var verifier = member(admin.tenantId(), TenantRole.VERIFIER);
        var approver = member(admin.tenantId(), TenantRole.RISK_APPROVER);
        UUID exposed = asset(admin, true, "2025-01-01");
        UUID recovered = asset(admin, true, "2025-01-01");
        UUID critical = ticket(admin, exposed, true, "2025-02-01", "CRITICAL");
        UUID high = ticket(admin, recovered, true, "2025-02-01", "HIGH");
        UUID low = ticket(admin, exposed, true, "2025-02-01", "LOW", null);
        breach(admin, critical, at("2025-02-04"), at("2025-02-04").plusHours(12));
        UUID firstClosure = close(admin, verifier, critical, "2025-02-05");
        reopen(admin, critical, firstClosure, "2025-02-06");
        close(admin, verifier, high, "2025-02-03");
        acceptRisk(admin, approver, low, 0, "2025-02-08", "2025-03-01");

        String before = fingerprint();
        var report = aggregation.measure(admin, FEBRUARY);
        assertEquals(2, report.population().assetPopulation());
        assertEquals(3, report.population().ticketPopulation());
        assertEquals(2, report.openTicketsAtCutoff());
        assertEquals(2, report.verifiedClosedInPeriod());
        assertEquals(1, report.reopenedInPeriod());
        assertEquals(1, report.observedSlaBreachesInPeriod());
        assertEquals(1, report.unknownDueAtCutoff());
        assertEquals(1, report.riskAcceptedAtCutoff());
        assertEquals(1, report.exposedAssetsAtCutoff());
        assertEquals(0, report.unverifiedResolvedAtCutoff());
        assertEquals(259200L, report.meanVerifiedRemediationSeconds());
        assertEquals(new BigDecimal("0.500000"), report.assetExposureRatio());
        assertEquals(new PostureAggregationService.SeverityCounts(1, 0, 0, 1, 0), report.openBySeverity());
        var exports = new PostureExportService(aggregation);
        byte[] bytes = exports.export(admin, FEBRUARY);
        assertArrayEquals(bytes, exports.export(admin, FEBRUARY));
        byte[] laterObservation = PostureExportService.encode(new PostureAggregationService.Metrics(
                new PosturePopulation(admin.tenantId(), FEBRUARY, report.population().observedAt().plusSeconds(1),
                        2, 3, 0, 0, 0, 0), 2, 2, 1, 1, 1, 1, 1, 0, 259200L, report.openBySeverity()));
        assertArrayEquals(bytes, laterObservation);
        var json = JsonMapper.builder().build().readTree(bytes);
        assertEquals(admin.tenantId().toString(), json.get("tenantId").asString());
        assertEquals(2L, json.at("/denominator/eligibleAssets").longValue());
        assertEquals(259200L, json.at("/summary/meanVerifiedRemediationSeconds").longValue());
        assertEquals("SOURCE_UNVERIFIED", json.at("/provenance/freshness").asString());
        assertTrue(json.get("snapshotId").asString().matches("sha256-[a-f0-9]{64}"));
        if (System.getenv("PATCHIT_TEST_POSTURE_EXPORT_PATH") != null) {
            Files.write(Path.of(System.getenv("PATCHIT_TEST_POSTURE_EXPORT_PATH")), bytes);
        }
        assertEquals(before, fingerprint());
    }

    @Test
    void handlesDuplicateSourcePausedSlaAndReopenedTicketWithoutInflation() {
        var admin = tenant();
        var verifier = member(admin.tenantId(), TenantRole.VERIFIER);
        var approver = member(admin.tenantId(), TenantRole.RISK_APPROVER);
        UUID asset = asset(admin, true, "2025-01-01");
        UUID recurring = ticket(admin, asset, true, "2025-02-01", "HIGH");
        UUID paused = ticket(admin, asset, true, "2025-02-01", "MEDIUM");
        UUID unverified = ticket(admin, asset, true, "2025-02-01", "INFO");
        UUID late = ticket(admin, asset, true, "2025-02-01", "LOW");
        acceptRisk(admin, approver, recurring, 0, "2025-02-01", "2025-03-10");
        acceptRisk(admin, approver, paused, 0, "2025-02-03", "2025-02-28");
        UUID firstClosure = close(admin, verifier, recurring, "2025-02-04");
        reopen(admin, recurring, firstClosure, "2025-02-05");
        UUID latestClosure = close(admin, verifier, recurring, "2025-02-09");
        reopen(admin, recurring, latestClosure, "2025-02-10");
        close(admin, verifier, late, "2025-03-01");
        transition(admin, unverified, "TRIAGE", "IN_PROGRESS", UUID.randomUUID(), at("2025-02-02"));
        transition(admin, unverified, "IN_PROGRESS", "AWAITING_RETEST", UUID.randomUUID(), at("2025-02-03"));
        transition(verifier, unverified, "AWAITING_RETEST", "RESOLVED", UUID.randomUUID(), at("2025-02-04"));
        pause(admin, paused);
        breach(admin, unverified, at("2025-02-02"), at("2025-02-03"));

        var beforeReplay = aggregation.measure(admin, FEBRUARY);
        assertEquals(0, jdbc.update("""
                INSERT INTO patchit.import_batches (tenant_id, import_batch_id, source_issuer,
                    source_export_id, source_schema_version)
                SELECT b.tenant_id, ?, b.source_issuer, b.source_export_id, b.source_schema_version
                FROM patchit.tickets t JOIN patchit.import_batches b USING (tenant_id, import_batch_id, source_issuer)
                WHERE t.tenant_id = ? AND t.ticket_id = ?
                ON CONFLICT (tenant_id, source_issuer, source_export_id) DO NOTHING
                """, UUID.randomUUID(), admin.tenantId(), recurring));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO patchit.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer,
                    source_finding_id, created_at)
                SELECT tenant_id, ?, asset_id, import_batch_id, source_issuer, source_finding_id, created_at
                FROM patchit.tickets WHERE tenant_id = ? AND ticket_id = ?
                """, UUID.randomUUID(), admin.tenantId(), recurring));
        String before = fingerprint();

        var report = aggregation.measure(admin, FEBRUARY);
        assertEquals(4, report.population().ticketPopulation());
        assertEquals(beforeReplay.population().ticketPopulation(), report.population().ticketPopulation());
        assertEquals(4, report.openTicketsAtCutoff());
        assertEquals(1, report.verifiedClosedInPeriod());
        assertEquals(1, report.reopenedInPeriod());
        assertEquals(0, report.observedSlaBreachesInPeriod());
        assertEquals(0, report.riskAcceptedAtCutoff());
        assertEquals(1, report.unverifiedResolvedAtCutoff());
        assertEquals(691200L, report.meanVerifiedRemediationSeconds());
        assertEquals(new PostureAggregationService.SeverityCounts(0, 1, 1, 1, 1), report.openBySeverity());
        assertEquals(before, fingerprint());
        assertEquals(1, aggregation.measure(admin, window("2025-03-01", "2025-04-01")).verifiedClosedInPeriod());
    }

    @Test
    void returnsNullRatesForEmptyCohort() {
        var admin = tenant();
        var empty = aggregation.measure(admin, FEBRUARY);
        assertNull(empty.assetExposureRatio());
        assertNull(empty.meanVerifiedRemediationSeconds());
        assertEquals(0, empty.openTicketsAtCutoff());
        assertThrows(IllegalArgumentException.class, () -> new PostureAggregationService.Metrics(
                empty.population(), 0, 0, 0, 0, 0, 0, 0, 0, 1L,
                new PostureAggregationService.SeverityCounts(0, 0, 0, 0, 0)));
        assertThrows(SecurityException.class, () -> aggregation.measure(null, FEBRUARY));
    }

    @Test
    void concurrentBackdatedCommitIsInvisibleUntilNextRead() throws Exception {
        var admin = tenant();
        try (var writer = Executors.newSingleThreadExecutor()) {
            var initial = population.read(admin, FEBRUARY, (parameters, observed) -> {
                var settings = jdbc.queryForList("""
                        SELECT current_setting('transaction_isolation') AS isolation,
                               current_setting('transaction_read_only') AS readonly
                        """).getFirst();
                assertEquals("repeatable read", settings.get("isolation"));
                assertEquals("on", settings.get("readonly"));
                try {
                    writer.submit(() -> asset(admin, true, "2025-02-01")).get(5, TimeUnit.SECONDS);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new AssertionError(interrupted);
                } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException failure) {
                    throw new AssertionError(failure);
                }
                return jdbc.queryForObject("SELECT count(*) FROM patchit.assets WHERE tenant_id = ?",
                        Long.class, admin.tenantId());
            });
            assertEquals(0L, initial);
        }
        assertEquals(1, population.measure(admin, FEBRUARY).assetPopulation());
    }

    private static void pause(SessionPrincipal admin, UUID ticket) {
        var started = at("2025-02-02");
        var paused = at("2025-02-03");
        jdbc.update("""
                INSERT INTO patchit.sla_history (tenant_id, ticket_id, event_id, actor_id, kind, recorded_at)
                VALUES (?, ?, ?, ?, 'RUNNING', ?)
                """, admin.tenantId(), ticket, UUID.randomUUID(), admin.principalId(), started);
        jdbc.update("""
                INSERT INTO patchit.sla_history (tenant_id, ticket_id, event_id, actor_id, kind, recorded_at,
                    interval_kind, interval_start, interval_end) VALUES (?, ?, ?, ?, 'PAUSED', ?, 'ACTIVE', ?, ?)
                """, admin.tenantId(), ticket, UUID.randomUUID(), admin.principalId(), paused, started, paused);
    }

    private static UUID close(SessionPrincipal admin, SessionPrincipal verifier, UUID ticket, String day) {
        var at = at(day);
        String state = jdbc.queryForObject("SELECT state FROM patchit.tickets WHERE tenant_id = ? AND ticket_id = ?",
                String.class, admin.tenantId(), ticket);
        if ("TRIAGE".equals(state)) {
            transition(admin, ticket, "TRIAGE", "IN_PROGRESS", UUID.randomUUID(), at.minusHours(2));
        }
        UUID request = UUID.randomUUID();
        transition(admin, ticket, "IN_PROGRESS", "AWAITING_RETEST", request, at.minusHours(1));
        jdbc.update("""
                INSERT INTO patchit.retest_requests (tenant_id, ticket_id, request_id, submitter_id, verifier_id,
                    evidence_ref, submitted_at, ticket_revision)
                SELECT tenant_id, ticket_id, ?, ?, ?, 'ev_request', ?, revision FROM patchit.tickets
                WHERE tenant_id = ? AND ticket_id = ?
                """, request, admin.principalId(), verifier.principalId(), at.minusHours(1), admin.tenantId(), ticket);
        UUID verification = UUID.randomUUID();
        transition(verifier, ticket, "AWAITING_RETEST", "RESOLVED", verification, at);
        jdbc.update("""
                INSERT INTO patchit.verifications (tenant_id, ticket_id, request_id, verification_id, verifier_id,
                    method, observed_at, recorded_at, outcome, evidence_ref, policy_version, ticket_revision)
                SELECT tenant_id, ticket_id, ?, ?, ?, 'MANUAL_REVIEW', ?, ?, 'PASSED', 'ev_pass',
                       'patchit-retest-policy/0', revision FROM patchit.tickets
                WHERE tenant_id = ? AND ticket_id = ?
                """, request, verification, verifier.principalId(), at, at, admin.tenantId(), ticket);
        return verification;
    }

    private static UUID transition(SessionPrincipal actor, UUID ticket, String from, String to, UUID request,
            OffsetDateTime occurredAt) {
        UUID event = UUID.randomUUID();
        Long revision = jdbc.queryForObject("""
                UPDATE patchit.tickets SET state = ? WHERE tenant_id = ? AND ticket_id = ? AND state = ?
                RETURNING revision
                """, Long.class, to, actor.tenantId(), ticket, from);
        jdbc.update("""
                INSERT INTO patchit.audit_events (tenant_id, event_id, actor_principal_id, ticket_id, event_type,
                    from_state, to_state, request_id, revision_after, occurred_at)
                VALUES (?, ?, ?, ?, 'TICKET_STATE_CHANGED', ?, ?, ?, ?, ?)
                """, actor.tenantId(), event, actor.principalId(), ticket, from, to, request, revision, occurredAt);
        return event;
    }

    private static void reopen(SessionPrincipal admin, UUID ticket, UUID verification, String day) {
        UUID occurrence = UUID.randomUUID();
        UUID audit = transition(admin, ticket, "RESOLVED", "IN_PROGRESS", occurrence, at(day));
        jdbc.update("""
                INSERT INTO patchit.ticket_recurrences (tenant_id, ticket_id, occurrence_id, verification_id,
                    actor_principal_id, audit_event_id, evidence_ref, ticket_revision)
                SELECT tenant_id, ticket_id, ?, ?, ?, ?, ?, revision FROM patchit.tickets
                WHERE tenant_id = ? AND ticket_id = ?
                """, occurrence, verification, admin.principalId(), audit, "ev_" + occurrence, admin.tenantId(), ticket);
    }

    private static void breach(SessionPrincipal admin, UUID ticket, OffsetDateTime due, OffsetDateTime observed) {
        jdbc.update("""
                INSERT INTO patchit.sla_history (tenant_id, ticket_id, event_id, actor_id, kind,
                    recorded_at, due_at, breach_at) VALUES (?, ?, ?, ?, 'BREACHED', ?, ?, ?)
                """, admin.tenantId(), ticket, UUID.randomUUID(), admin.principalId(), observed, due, due);
    }

    private static void acceptRisk(SessionPrincipal owner, SessionPrincipal approver, UUID ticket,
            long revision, String start, String expiry) {
        UUID audit = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO patchit.audit_events (tenant_id, event_id, actor_principal_id, ticket_id, event_type,
                    occurred_at) VALUES (?, ?, ?, ?, 'RISK_EXCEPTION_RECORDED', ?)
                """, owner.tenantId(), audit, approver.principalId(), ticket, at(start));
        jdbc.update("""
                INSERT INTO patchit.risk_acceptances (tenant_id, ticket_id, acceptance_id, ticket_revision,
                    approver_id, owner_id, audit_event_id, reason, approved_at, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, 'synthetic approved exception', ?, ?)
                """, owner.tenantId(), ticket, UUID.randomUUID(), revision, approver.principalId(),
                owner.principalId(), audit, at(start), at(expiry));
    }

    private static PosturePopulation.Window window(String start, String end) {
        return new PosturePopulation.Window(at(start).toInstant(), at(end).toInstant());
    }

    private static OffsetDateTime at(String day) {
        return OffsetDateTime.parse(day + "T00:00:00Z");
    }

    private static SessionPrincipal tenant() {
        return tenant(UUID.randomUUID());
    }

    private static SessionPrincipal tenant(UUID tenant) {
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
        return ticket(admin, asset, bound, day, severity, at(day).plusDays(3));
    }

    private static UUID ticket(SessionPrincipal admin, UUID asset, boolean bound, String day, String severity,
            OffsetDateTime due) {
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
                    """, tenant, batch, finding, severity, due, at(day));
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
