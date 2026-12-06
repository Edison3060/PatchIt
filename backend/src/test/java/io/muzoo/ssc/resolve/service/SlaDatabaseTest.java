package io.muzoo.ssc.resolve.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.resolve.ResolveApplication;
import io.muzoo.ssc.resolve.domain.AssetFindingLink.SourceRevision;
import io.muzoo.ssc.resolve.domain.SlaEvent;
import io.muzoo.ssc.resolve.domain.SlaEvent.Kind;
import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@EnabledIfEnvironmentVariable(named = "RESOLVE_SLA_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/resolve_test_session14_[a-z0-9]+")
class SlaDatabaseTest {
    private static final Instant DUE = Instant.parse("2026-12-01T00:00:00Z");
    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;

    @BeforeAll
    static void start() throws Exception {
        String url = System.getenv("RESOLVE_SLA_TEST_DATABASE_URL");
        String password = UUID.randomUUID().toString();
        try (var connection = DriverManager.getConnection(url, "resolve_test", password);
                var statement = connection.createStatement();
                var rows = statement.executeQuery("SELECT to_regnamespace('resolve') IS NULL")) {
            assertTrue(rows.next() && rows.getBoolean(1), "Database must be fresh and disposable");
        }
        context = SpringApplication.run(ResolveApplication.class,
                "--spring.datasource.url=" + url, "--spring.datasource.username=resolve_test",
                "--spring.datasource.password=" + password,
                "--spring.datasource.hikari.data-source-properties.socketTimeout=10",
                "--APP_SESSION_SECRET=" + UUID.randomUUID(), "--APP_CORS_ORIGINS=http://127.0.0.1",
                "--server.address=127.0.0.1", "--server.port=0",
                "--resolve.asset-management.internal-enabled=true", "--resolve.import.internal-enabled=true",
                "--resolve.ticket-workflow.internal-enabled=true",
                "--logging.level.io.muzoo.ssc.resolve.service.SlaTicketScope=DEBUG",
                "--logging.level.io.muzoo.ssc.resolve.service.SlaHistoryService=DEBUG");
        jdbc = context.getBean(JdbcTemplate.class);
        assertTrue(context.getBeansOfType(SlaEscalationService.class).isEmpty());
        assertTrue(context.getBeansOfType(SlaHistoryService.class).isEmpty());
    }

    @AfterAll
    static void stop() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void queuesExactlyAtThresholdAndAcknowledgesWithSameId() throws Exception {
        var admin = newAdmin();
        var ticketId = importedTicket(admin, true);
        var clock = new TestClock(DUE.plusSeconds(29));
        var escalation = new SlaEscalationService(scope(clock));
        var policy = policy(admin);
        assertTrue(escalation.enqueue(admin, ticketId, policy).isEmpty());
        clock.now = DUE.plusSeconds(30);
        var deliveryId = escalation.enqueue(admin, ticketId, policy).orElseThrow();
        assertTrue(escalation.enqueue(admin, ticketId, policy).isEmpty());
        assertEquals(DUE, jdbc.queryForObject("""
                SELECT due_at FROM resolve.sla_outbox WHERE tenant_id = ? AND ticket_id = ?
                """, Timestamp.class, admin.tenantId(), ticketId).toInstant());
        assertEquals("synthetic/1:review-team", jdbc.queryForObject("""
                SELECT policy_version || ':' || route_key FROM resolve.sla_outbox
                WHERE tenant_id = ? AND ticket_id = ?
                """, String.class, admin.tenantId(), ticketId));
        assertEquals(new SlaEscalationService.Item(deliveryId, SlaEscalationService.State.PENDING,
                1, DUE.plusSeconds(90)), escalation.recordAttempt(admin, ticketId, deliveryId, 0,
                        SlaEscalationService.Result.TRANSIENT_FAILURE).orElseThrow());
        assertTrue(escalation.recordAttempt(admin, ticketId, deliveryId, 1,
                SlaEscalationService.Result.ACKNOWLEDGED).isEmpty());
        clock.now = DUE.plusSeconds(90);
        assertEquals(new SlaEscalationService.Item(deliveryId, SlaEscalationService.State.ACKNOWLEDGED,
                2, null), escalation.recordAttempt(admin, ticketId, deliveryId, 1,
                        SlaEscalationService.Result.ACKNOWLEDGED).orElseThrow());
        assertTrue(escalation.recordAttempt(admin, ticketId, deliveryId, 2,
                SlaEscalationService.Result.ACKNOWLEDGED).isEmpty());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM resolve.sla_outbox WHERE tenant_id = ?",
                Integer.class, admin.tenantId()));
    }

    @Test
    void concurrentTicksAndRepeatedTransientFailuresAreBounded() throws Exception {
        var admin = newAdmin();
        var foreign = newAdmin();
        var ticketId = importedTicket(admin, true);
        var unknownId = importedTicket(admin, false);
        var clock = new TestClock(DUE.plusSeconds(30));
        var escalation = new SlaEscalationService(scope(clock));
        var policy = policy(admin);
        assertTrue(escalation.enqueue(admin, unknownId, policy).isEmpty());
        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> escalation.enqueue(foreign, ticketId, policy(foreign))).getMessage());
        assertThrows(SecurityException.class, () -> escalation.enqueue(admin, ticketId, policy(foreign)));
        UUID deliveryId;
        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var left = executor.submit(() -> {
                start.await();
                return escalation.enqueue(admin, ticketId, policy);
            });
            var right = executor.submit(() -> {
                start.await();
                return escalation.enqueue(admin, ticketId, policy);
            });
            start.countDown();
            var leftResult = left.get(10, TimeUnit.SECONDS);
            var rightResult = right.get(10, TimeUnit.SECONDS);
            assertTrue(leftResult.isPresent() ^ rightResult.isPresent());
            deliveryId = leftResult.or(() -> rightResult).orElseThrow();
        }
        var failure = SlaEscalationService.Result.TRANSIENT_FAILURE;
        assertThrows(SecurityException.class, () -> escalation.recordAttempt(foreign, ticketId, deliveryId, 0, failure));
        assertTrue(escalation.recordAttempt(admin, ticketId, UUID.randomUUID(), 0, failure).isEmpty());
        for (int count = 0; count < 3; count++) {
            var attempt = escalation.recordAttempt(admin, ticketId, deliveryId, count, failure).orElseThrow();
            assertEquals(deliveryId, attempt.id());
            assertEquals(count + 1, attempt.attempts());
            assertTrue(escalation.recordAttempt(admin, ticketId, deliveryId, count, failure).isEmpty());
            assertEquals(count == 2 ? SlaEscalationService.State.EXHAUSTED : SlaEscalationService.State.PENDING,
                    attempt.state());
            clock.now = clock.now.plusSeconds(60);
        }
        for (int repeat = 0; repeat < 5; repeat++) {
            assertTrue(escalation.recordAttempt(admin, ticketId, deliveryId, 3, failure).isEmpty());
            assertTrue(escalation.enqueue(admin, ticketId, policy).isEmpty());
        }
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE resolve.sla_outbox SET route_key = 'new-route' WHERE delivery_id = ?
                """, deliveryId));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("DELETE FROM resolve.sla_outbox WHERE delivery_id = ?", deliveryId));
        assertEquals("EXHAUSTED:3:true", jdbc.queryForObject("""
                SELECT state || ':' || attempts || ':' || (next_attempt_at IS NULL)
                FROM resolve.sla_outbox WHERE tenant_id = ? AND ticket_id = ?
                """, String.class, admin.tenantId(), ticketId));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM resolve.sla_outbox WHERE tenant_id = ?",
                Integer.class, admin.tenantId()));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM resolve.sla_outbox WHERE tenant_id = ?",
                Integer.class, foreign.tenantId()));
    }

    @Test
    void reconcilesBreachCountAndClockIntervalsAtAnAsOfCutoff() throws Exception {
        var admin = newAdmin();
        var ticketId = importedTicket(admin, true);
        var unknownId = importedTicket(admin, false);
        var start = DUE.minusSeconds(60);
        var observed = DUE.plusSeconds(1);
        var paused = DUE.plusSeconds(30);
        var resumed = DUE.plusSeconds(50);
        var clock = new TestClock(start);
        var history = new SlaHistoryService(scope(clock));
        history.recordClock(admin, ticketId, SlaClockService.Status.RUNNING);

        clock.now = DUE;
        assertFalse(history.observeBreach(admin, ticketId));
        clock.now = observed;
        assertTrue(history.observeBreach(admin, ticketId));
        assertFalse(history.observeBreach(admin, ticketId));
        assertFalse(history.observeBreach(admin, unknownId));

        clock.now = paused;
        history.recordClock(admin, ticketId, SlaClockService.Status.PAUSED);
        clock.now = resumed;
        history.recordClock(admin, ticketId, SlaClockService.Status.RUNNING);
        var report = history.report(admin, ticketId, resumed);
        assertEquals("resolve-sla-history/0", report.schemaVersion());
        assertEquals(ticketId, report.ticketId());
        assertEquals(resumed, report.asOf());
        assertEquals(1L, report.breachCount());
        assertEquals(List.of(Kind.RUNNING, Kind.BREACHED, Kind.PAUSED, Kind.RUNNING),
                report.events().stream().map(SlaEvent::kind).toList());
        var breach = report.events().get(1);
        assertEquals(DUE, breach.dueAt());
        assertEquals(DUE, breach.breachAt());
        assertEquals(observed, breach.recordedAt());
        assertEquals(new SlaEvent.Interval(SlaEvent.IntervalKind.ACTIVE, start, paused),
                report.events().get(2).interval());
        assertEquals(new SlaEvent.Interval(SlaEvent.IntervalKind.PAUSE, paused, resumed),
                report.events().get(3).interval());

        var before = history.report(admin, ticketId, observed.minusNanos(1));
        assertEquals(0L, before.breachCount());
        assertEquals(List.of(report.events().getFirst()), before.events());
        var atObservation = history.report(admin, ticketId, observed);
        assertEquals(1L, atObservation.breachCount());
        assertEquals(report.events().subList(0, 2), atObservation.events());
        assertEquals(0L, history.report(admin, unknownId, resumed).breachCount());

        clock.now = resumed.plusSeconds(1);
        jdbc.update("UPDATE resolve.tickets SET state = 'RISK_ACCEPTED' WHERE tenant_id = ? AND ticket_id = ?",
                admin.tenantId(), ticketId);
        history.recordClock(admin, ticketId, SlaClockService.Status.STOPPED);
        assertTrue(history.recordOutcome(admin, ticketId, Kind.RISK_ACCEPTED));
        assertFalse(history.recordOutcome(admin, ticketId, Kind.RISK_ACCEPTED));
        var later = history.report(admin, ticketId, clock.now);
        assertEquals(Kind.RISK_ACCEPTED, later.events().getLast().kind());
        assertEquals(1L, later.breachCount());
        assertEquals(report, history.report(admin, ticketId, resumed));
        assertEquals(List.of(admin.principalId()), jdbc.queryForList("""
                SELECT DISTINCT actor_id FROM resolve.sla_history WHERE tenant_id = ? AND ticket_id = ?
                """, UUID.class, admin.tenantId(), ticketId));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void rejectsBackdatingAndUnauthorizedOutcomeWithoutRewritingHistory(CapturedOutput output) throws Exception {
        var admin = newAdmin();
        var foreign = newAdmin();
        var ticketId = importedTicket(admin, true);
        var now = DUE.plusSeconds(1);
        var clock = new TestClock(now);
        var history = new SlaHistoryService(scope(clock));
        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var first = executor.submit(() -> {
                start.await();
                return history.observeBreach(admin, ticketId);
            });
            var second = executor.submit(() -> {
                start.await();
                return history.observeBreach(admin, ticketId);
            });
            start.countDown();
            assertTrue(first.get(10, TimeUnit.SECONDS) ^ second.get(10, TimeUnit.SECONDS));
        }
        var before = history.report(admin, ticketId, now);
        var eventId = before.events().getFirst().eventId();

        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> history.recordOutcome(foreign, ticketId, Kind.RISK_ACCEPTED)).getMessage());
        assertThrows(SecurityException.class, () -> history.report(foreign, ticketId, now));
        assertEquals("SLA_OUTCOME_UNAVAILABLE", assertThrows(IllegalStateException.class,
                () -> history.recordOutcome(admin, ticketId, Kind.RISK_ACCEPTED)).getMessage());
        assertEquals("SLA_CUTOFF_IN_FUTURE", assertThrows(IllegalStateException.class,
                () -> history.report(admin, ticketId, now.plusSeconds(1))).getMessage());
        clock.now = DUE;
        assertEquals("SLA_HISTORY_CLOCK_REVERSED", assertThrows(IllegalStateException.class,
                () -> history.recordClock(admin, ticketId, SlaClockService.Status.RUNNING)).getMessage());
        clock.now = now;

        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE resolve.sla_history SET breach_at = ? WHERE tenant_id = ? AND event_id = ?
                """, SlaTicketScope.timestamp(now), admin.tenantId(), eventId));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO resolve.sla_history (tenant_id, ticket_id, event_id, actor_id, kind, recorded_at)
                VALUES (?, ?, ?, ?, 'RUNNING', ?)
                """, admin.tenantId(), ticketId, UUID.randomUUID(), admin.principalId(),
                SlaTicketScope.timestamp(DUE)));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                DELETE FROM resolve.sla_history WHERE tenant_id = ? AND event_id = ?
                """, admin.tenantId(), eventId));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.execute("TRUNCATE resolve.sla_history"));
        assertEquals(before, history.report(admin, ticketId, now));
        assertEquals("TRIAGE", jdbc.queryForObject("""
                SELECT state FROM resolve.tickets WHERE tenant_id = ? AND ticket_id = ?
                """, String.class, admin.tenantId(), ticketId));
        jdbc.update("UPDATE resolve.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                admin.tenantId(), admin.principalId());
        assertThrows(SecurityException.class, () -> history.report(admin, ticketId, now));
        var diagnostics = output.getAll().lines().filter(line -> line.contains("SLA_")).toList();
        assertTrue(diagnostics.stream().anyMatch(line -> line.contains("SLA_HISTORY_CLOCK_REVERSED")));
        assertTrue(diagnostics.stream().anyMatch(line -> line.contains("SLA_TICKET_SCOPE_UNAVAILABLE")));
        assertFalse(diagnostics.stream().anyMatch(line -> line.contains(ticketId.toString())
                || line.contains(admin.tenantId().toString())));
    }

    private static SlaTicketScope scope(Clock clock) {
        return new SlaTicketScope(jdbc, context.getBean(TransactionTemplate.class),
                context.getBean(ActiveMembership.class), clock);
    }

    private static SlaEscalationService.Policy policy(SessionPrincipal admin) {
        return new SlaEscalationService.Policy(admin.tenantId(), "synthetic/1", "review-team", 30, 60, 3);
    }

    private static SessionPrincipal newAdmin() {
        UUID tenant = UUID.randomUUID();
        UUID principal = UUID.randomUUID();
        String login = principal.toString();
        String hash = "$2a$12$" + "x".repeat(53);
        jdbc.update("INSERT INTO resolve.tenants (tenant_id, tenant_key) VALUES (?, ?)", tenant, tenant.toString());
        jdbc.update("INSERT INTO resolve.principals (principal_id, login_name, password_hash) VALUES (?, ?, ?)",
                principal, login, hash);
        jdbc.update("INSERT INTO resolve.memberships (tenant_id, principal_id, role, active) VALUES (?, ?, ?, true)",
                tenant, principal, TenantRole.ADMINISTRATOR.name());
        return new SessionPrincipal(principal, tenant, login, hash, TenantRole.ADMINISTRATOR);
    }

    private static UUID importedTicket(SessionPrincipal admin, boolean hasDeadline) throws Exception {
        var asset = context.getBean(AssetIdentityService.class).create(admin,
                "inventory:" + UUID.randomUUID(), "Synthetic SLA asset", "test");
        String input = Files.readString(Path.of("../contracts/fixtures/session-13/import-sla-valid.json"))
                .replace("11111111-1111-4111-8111-111111111111", admin.tenantId().toString());
        var imported = context.getBean(TaskImportService.class).importValidatedInternal(
                admin.tenantId(), "rescore.provisional", input);
        var revision = hasDeadline
                ? new SourceRevision(imported.importBatchId(),
                        UUID.fromString("33333333-3333-4333-8333-333333333333"), "CMDB:asset-001")
                : new SourceRevision(imported.importBatchId(),
                        UUID.fromString("44444444-4444-4444-8444-444444444444"), "CMDB:asset-002");
        context.getBean(AssetFindingService.class).associate(admin, asset.assetId(), revision);
        return context.getBean(TicketCreationService.class).create(admin, asset.assetId(), revision).ticketId();
    }

    private static final class TestClock extends Clock {
        private Instant now;

        TestClock(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            if (!ZoneOffset.UTC.equals(zone)) {
                throw new UnsupportedOperationException();
            }
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
