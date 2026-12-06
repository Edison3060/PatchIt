package io.muzoo.ssc.resolve.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.resolve.ResolveApplication;
import io.muzoo.ssc.resolve.domain.AssetFindingLink.SourceRevision;
import io.muzoo.ssc.resolve.domain.RetestRequest;
import io.muzoo.ssc.resolve.domain.RiskAcceptance;
import io.muzoo.ssc.resolve.domain.Ticket.State;
import io.muzoo.ssc.resolve.domain.TicketRecurrence;
import io.muzoo.ssc.resolve.domain.Verification;
import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.Callable;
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
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@EnabledIfEnvironmentVariable(named = "RESOLVE_RETEST_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/resolve_test_session15_[a-z0-9]+")
@ExtendWith(OutputCaptureExtension.class)
class RetestDatabaseTest {
    private static final UUID FINDING = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static RetestService service;

    @BeforeAll
    static void start() throws Exception {
        String url = System.getenv("RESOLVE_RETEST_TEST_DATABASE_URL");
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
                "--resolve.ticket-recurrence.internal-enabled=true",
                "--logging.level.io.muzoo.ssc.resolve.service.TicketWorkflowService=DEBUG",
                "--logging.level.io.muzoo.ssc.resolve.service.RetestService=DEBUG",
                "--logging.level.io.muzoo.ssc.resolve.service.RiskAcceptanceService=DEBUG");
        jdbc = context.getBean(JdbcTemplate.class);
        assertTrue(context.getBeansOfType(RetestService.class).isEmpty());
        service = new RetestService(jdbc, context.getBean(ActiveMembership.class),
                context.getBean(TransactionTemplate.class));
    }

    @AfterAll
    static void stop() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void submitsEvidenceAndReplaysTheSameAwaitingRetestReceipt() throws Exception {
        var sample = sample();
        var command = request(sample.verifier());
        var receipt = service.submit(sample.assignee(), sample.ticket(), command);
        var record = receipt.request();
        assertFalse(receipt.replayed());
        assertEquals(sample.ticket(), record.ticketId());
        assertEquals(command.requestId(), record.requestId());
        assertEquals(sample.assignee().principalId(), record.submitterId());
        assertEquals(sample.verifier().principalId(), record.verifierId());
        assertEquals("ev_fix_01", record.evidenceRef());
        assertEquals(2L, record.revision());
        assertEquals(new RetestRequest.Receipt(record, true),
                service.submit(sample.assignee(), sample.ticket(), command));
        assertEquals("AWAITING_RETEST:2:" + FINDING, ticketState(sample));
        assertEquals("IN_PROGRESS:AWAITING_RETEST:2:" + record.submitterId(),
                audit(sample, record.requestId()));
        assertEquals(1, requests(sample));
    }

    @Test
    void missingEvidenceSelfReviewAndForeignSelectionLeaveTicketUnchanged(CapturedOutput output) throws Exception {
        var sample = sample();
        var foreign = sample();
        String initial = ticketState(sample);
        UUID requestId = UUID.randomUUID();
        assertEquals("INVALID_RETEST_REQUEST", assertThrows(IllegalArgumentException.class,
                () -> new RetestRequest.Command(RetestRequest.VERSION, requestId, 1L,
                        sample.verifier().principalId(), null)).getMessage());
        assertEquals("REVIEWER_MUST_BE_INDEPENDENT", assertThrows(IllegalArgumentException.class,
                () -> service.submit(sample.assignee(), sample.ticket(), request(sample.assignee()))).getMessage());
        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> service.submit(foreign.assignee(), sample.ticket(), request(foreign.verifier()))).getMessage());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.submit(sample.assignee(), sample.ticket(), request(foreign.verifier()))).getStatusCode());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.submit(sample.assignee(), sample.ticket(),
                        new RetestRequest.Command(RetestRequest.VERSION, requestId, 0L,
                                sample.verifier().principalId(), "ev_fix_01"))).getStatusCode());
        assertEquals(initial, ticketState(sample));
        assertEquals(0, requests(sample));
        assertEquals(0, transitions(sample, "AWAITING_RETEST"));
        assertEquals(0, transitions(sample, "RESOLVED"));

        var diagnostics = output.getAll().lines().filter(line -> line.contains("Retest denied")).toList();
        assertTrue(diagnostics.stream().anyMatch(line -> line.endsWith("REVIEWER_MUST_BE_INDEPENDENT")));
        assertTrue(diagnostics.stream().anyMatch(line -> line.endsWith("RESOURCE_UNAVAILABLE")));
        assertFalse(diagnostics.stream().anyMatch(line -> line.contains(sample.ticket().toString())
                || line.contains(sample.assignee().tenantId().toString()) || line.contains("ev_fix_01")));
    }

    @Test
    void competingRequestsWriteOneReceiptAndLeaveItImmutable() throws Exception {
        var sample = sample();
        var first = request(sample.verifier());
        var second = request(sample.verifier());
        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var left = executor.submit(() -> submitAfter(start, sample, first));
            var right = executor.submit(() -> submitAfter(start, sample, second));
            start.countDown();
            assertTrue(left.get(10, TimeUnit.SECONDS) ^ right.get(10, TimeUnit.SECONDS));
        }
        assertEquals("AWAITING_RETEST:2:" + FINDING, ticketState(sample));
        assertEquals(1, requests(sample));
        assertEquals(1, transitions(sample, "AWAITING_RETEST"));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE resolve.retest_requests SET evidence_ref = 'ev_changed' WHERE ticket_id = ?",
                        sample.ticket()));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("DELETE FROM resolve.retest_requests WHERE ticket_id = ?", sample.ticket()));
        assertEquals(1, requests(sample));
    }

    @Test
    void selectedVerifierResolvesOnceWithTraceableEvidence() throws Exception {
        var sample = sample();
        var submitted = service.submit(sample.assignee(), sample.ticket(), request(sample.verifier())).request();
        var command = verdict(submitted, Verification.Outcome.PASSED);
        var receipt = service.recordVerification(sample.verifier(), sample.ticket(), command);
        var result = receipt.verification();
        assertFalse(receipt.replayed());
        assertEquals(sample.ticket(), result.ticketId());
        assertEquals(submitted.requestId(), result.requestId());
        assertEquals(command.verificationId(), result.verificationId());
        assertEquals(sample.verifier().principalId(), result.verifierId());
        assertEquals(command.observedAt(), result.observedAt());
        assertTrue(!result.recordedAt().isBefore(result.observedAt()));
        assertEquals(Verification.Method.RETEST_REPORT, result.method());
        assertEquals(Verification.Outcome.PASSED, result.outcome());
        assertEquals("ev_retest_01", result.evidenceRef());
        assertEquals(Verification.POLICY_VERSION, result.policyVersion());
        assertEquals(3L, result.revision());
        assertEquals(new Verification.Receipt(result, true),
                service.recordVerification(sample.verifier(), sample.ticket(), command));
        assertEquals("RESOLVED:3:" + FINDING, ticketState(sample));
        assertEquals("AWAITING_RETEST:RESOLVED:3:" + result.verifierId(), audit(sample, result.verificationId()));
        assertEquals(1, transitions(sample, "RESOLVED"));
        assertEquals(1, requests(sample));
        assertEquals(1, verifications(sample));
        assertEquals("RETEST_REPORT:PASSED:ev_retest_01:" + Verification.POLICY_VERSION,
                jdbc.queryForObject("""
                        SELECT method || ':' || outcome || ':' || evidence_ref || ':' || policy_version
                        FROM resolve.verifications WHERE tenant_id = ? AND ticket_id = ? AND request_id = ?
                        """, String.class, sample.assignee().tenantId(), sample.ticket(), submitted.requestId()));
    }

    @Test
    void wrongVerifiersAndInvalidObservationDoNotWrite(CapturedOutput output) throws Exception {
        var sample = sample();
        var foreign = sample();
        var anotherVerifier = member(sample.assignee().tenantId(), TenantRole.VERIFIER);
        var submitted = service.submit(sample.assignee(), sample.ticket(), request(sample.verifier())).request();
        var command = verdict(submitted, Verification.Outcome.PASSED);
        for (var actor : new SessionPrincipal[] {sample.assignee(), anotherVerifier, foreign.verifier()}) {
            assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                    () -> service.recordVerification(actor, sample.ticket(), command)).getMessage());
        }
        for (var observedAt : new Instant[] {submitted.submittedAt().minusSeconds(1),
                submitted.submittedAt().plusSeconds(600)}) {
            assertEquals("INVALID_VERIFICATION_EVIDENCE", assertThrows(IllegalArgumentException.class,
                    () -> service.recordVerification(sample.verifier(), sample.ticket(),
                            new Verification.Command(Verification.VERSION, command.verificationId(),
                                    command.requestId(), command.expectedRevision(), command.method(), observedAt,
                                    command.outcome(), command.evidenceRef(), command.policyVersion()))).getMessage());
        }
        assertEquals("INVALID_VERIFICATION_EVIDENCE", assertThrows(IllegalArgumentException.class,
                () -> service.recordVerification(sample.verifier(), sample.ticket(),
                        verdict(submitted, Verification.Outcome.PASSED, submitted.evidenceRef()))).getMessage());
        jdbc.update("UPDATE resolve.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                sample.verifier().tenantId(), sample.verifier().principalId());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> service.recordVerification(sample.verifier(), sample.ticket(), command)).getStatusCode());
        assertEquals("AWAITING_RETEST:2:" + FINDING, ticketState(sample));
        assertEquals(1, requests(sample));
        assertEquals(0, verifications(sample));
        assertEquals(0, transitions(sample, "RESOLVED"));

        var diagnostics = output.getAll().lines().filter(line -> line.contains("Retest denied")).toList();
        assertTrue(diagnostics.stream().anyMatch(line -> line.endsWith("INVALID_VERIFICATION_EVIDENCE")));
        assertTrue(diagnostics.stream().anyMatch(line -> line.endsWith("RESOURCE_UNAVAILABLE")));
        assertFalse(diagnostics.stream().anyMatch(line -> line.contains(sample.ticket().toString())
                || line.contains(sample.verifier().principalId().toString()) || line.contains("ev_retest_01")));
    }

    @Test
    void competingFailuresLeaveTheTicketOpenAndConflictingPassDoesNotOverwrite() throws Exception {
        var sample = sample();
        var submitted = service.submit(sample.assignee(), sample.ticket(), request(sample.verifier())).request();
        var left = verdict(submitted, Verification.Outcome.FAILED);
        var right = verdict(submitted, Verification.Outcome.FAILED, "ev_retest_02");
        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var first = executor.submit(() -> verifyAfter(start, sample, left));
            var second = executor.submit(() -> verifyAfter(start, sample, right));
            start.countDown();
            assertTrue(first.get(10, TimeUnit.SECONDS) ^ second.get(10, TimeUnit.SECONDS));
        }
        var pass = verdict(submitted, Verification.Outcome.PASSED);
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> service.recordVerification(sample.verifier(), sample.ticket(), pass)).getStatusCode());
        assertEquals("IN_PROGRESS:3:" + FINDING, ticketState(sample));
        assertEquals(0, transitions(sample, "RESOLVED"));
        assertEquals(2, transitions(sample, "IN_PROGRESS"));
        assertEquals(1, verifications(sample));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("UPDATE resolve.verifications SET outcome = 'PASSED' WHERE ticket_id = ?",
                        sample.ticket()));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("DELETE FROM resolve.verifications WHERE ticket_id = ?", sample.ticket()));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.execute("TRUNCATE resolve.verifications, resolve.ticket_recurrences"));
        assertEquals("FAILED", jdbc.queryForObject("""
                SELECT outcome FROM resolve.verifications WHERE tenant_id = ? AND ticket_id = ?
                """, String.class, sample.assignee().tenantId(), sample.ticket()));
    }

    @Test
    void verificationPersistenceFailureRollsBackTransitionAndAudit() throws Exception {
        var sample = sample();
        var submitted = service.submit(sample.assignee(), sample.ticket(), request(sample.verifier())).request();
        var failing = verdict(submitted, Verification.Outcome.PASSED, "ev_force_rollback");
        jdbc.execute("""
                ALTER TABLE resolve.verifications ADD CONSTRAINT verification_test_failure
                    CHECK (evidence_ref <> 'ev_force_rollback') NOT VALID
                """);
        try {
            assertThrows(DataIntegrityViolationException.class,
                    () -> service.recordVerification(sample.verifier(), sample.ticket(), failing));
        } finally {
            jdbc.execute("ALTER TABLE resolve.verifications DROP CONSTRAINT verification_test_failure");
        }
        assertEquals("AWAITING_RETEST:2:" + FINDING, ticketState(sample));
        assertEquals(0, transitions(sample, "RESOLVED"));
        assertEquals(1, requests(sample));
        assertEquals(0, verifications(sample));
        assertFalse(service.recordVerification(sample.verifier(), sample.ticket(), failing).replayed());
        assertEquals("RESOLVED:3:" + FINDING, ticketState(sample));
        assertEquals(1, verifications(sample));
        assertEquals(1, transitions(sample, "RESOLVED"));
    }

    @Test
    void verifiedTicketReopensWithTheSameIdentitySlaAndHistory() throws Exception {
        var sample = sample();
        var passed = resolve(sample);
        var workflow = context.getBean(TicketWorkflowService.class);
        var command = recurrence(passed, "ev_recurrence_01");
        String originalSla = importedSla(sample);
        assertTrue(originalSla.endsWith(":rescore-synthetic/2026-11"));
        assertEquals("RESOLVED:3:" + FINDING, ticketState(sample));

        var receipt = workflow.reopen(sample.verifier(), sample.ticket(), command);
        assertEquals(new TicketRecurrence.Receipt(sample.ticket(), command.occurrenceId(),
                passed.verificationId(), 4L, false), receipt);
        assertEquals("IN_PROGRESS:4:" + FINDING, ticketState(sample));
        assertEquals(originalSla, importedSla(sample));
        assertEquals("RESOLVED:IN_PROGRESS:4:" + sample.verifier().principalId(),
                audit(sample, command.occurrenceId()));
        assertEquals(1, requests(sample));
        assertEquals(1, verifications(sample));
        assertEquals(1, recurrences(sample));
        assertEquals("PASSED:ev_retest_01", jdbc.queryForObject("""
                SELECT outcome || ':' || evidence_ref FROM resolve.verifications
                WHERE tenant_id = ? AND ticket_id = ?
                """, String.class, sample.assignee().tenantId(), sample.ticket()));
    }

    @Test
    void recurrenceRejectsUnauthorizedAndStaleCommandsAndReplaysOnlyOnce(CapturedOutput output)
            throws Exception {
        var sample = sample();
        var foreign = sample();
        var passed = resolve(sample);
        var workflow = context.getBean(TicketWorkflowService.class);
        var command = recurrence(passed, "ev_recurrence_01");
        var sameTenantVerifier = member(sample.assignee().tenantId(), TenantRole.VERIFIER);
        for (var actor : new SessionPrincipal[] {sample.assignee(), foreign.verifier(), sameTenantVerifier}) {
            assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                    () -> workflow.reopen(actor, sample.ticket(), command)).getMessage());
        }
        var stale = new TicketRecurrence.Command(TicketRecurrence.VERSION, UUID.randomUUID(),
                passed.verificationId(), 2L, "ev_stale");
        for (var rejected : new TicketRecurrence.Command[] {stale, recurrence(passed, "ev_retest_01")}) {
            assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                    () -> workflow.reopen(sample.verifier(), sample.ticket(), rejected)).getStatusCode());
        }
        assertEquals("RESOLVED:3:" + FINDING, ticketState(sample));
        assertEquals(0, recurrences(sample));
        assertEquals(1, transitions(sample, "IN_PROGRESS"));

        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var reopen = (Callable<TicketRecurrence.Receipt>) () -> {
                start.await();
                return workflow.reopen(sample.verifier(), sample.ticket(), command);
            };
            var left = executor.submit(reopen);
            var right = executor.submit(reopen);
            start.countDown();
            var first = left.get(10, TimeUnit.SECONDS);
            var second = right.get(10, TimeUnit.SECONDS);
            assertTrue(first.replayed() ^ second.replayed());
            assertEquals(first.ticketId(), second.ticketId());
            assertEquals(first.revision(), second.revision());
        }
        var changed = new TicketRecurrence.Command(TicketRecurrence.VERSION, command.occurrenceId(),
                command.verificationId(), command.expectedRevision(), "ev_changed");
        for (var rejected : new TicketRecurrence.Command[] {changed, recurrence(passed, "ev_new_id")}) {
            assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                    () -> workflow.reopen(sample.verifier(), sample.ticket(), rejected)).getStatusCode());
        }

        UUID tenant = sample.assignee().tenantId();
        var importer = context.getBean(TaskImportService.class);
        String raw = inputFor(tenant);
        assertTrue(importer.importValidatedInternal(tenant, "rescore.provisional", raw).replayed());
        assertEquals("Conflicting source export requires review", assertThrows(IllegalStateException.class,
                () -> importer.importValidatedInternal(tenant, "rescore.provisional",
                        raw.replace("2026-12-01T00:00:00Z", "2026-12-02T00:00:00Z"))).getMessage());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM resolve.tickets WHERE tenant_id = ?",
                Integer.class, tenant));
        assertEquals("IN_PROGRESS:4:" + FINDING, ticketState(sample));
        assertEquals(1, recurrences(sample));
        assertEquals(2, transitions(sample, "IN_PROGRESS"));
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update("DELETE FROM resolve.ticket_recurrences WHERE ticket_id = ?", sample.ticket()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.execute("TRUNCATE resolve.ticket_recurrences"));

        var diagnostics = output.getAll().lines().filter(line -> line.contains("Ticket recurrence denied")).toList();
        assertTrue(diagnostics.stream().anyMatch(line -> line.endsWith("RECURRENCE_CONFLICT")));
        assertFalse(diagnostics.stream().anyMatch(line -> line.contains(sample.ticket().toString())
                || line.contains(tenant.toString()) || line.contains("ev_retest_01")));
    }

    @Test
    void failedRecurrencePersistenceRollsBackItsStateAndAudit() throws Exception {
        var sample = sample();
        var passed = resolve(sample);
        var workflow = context.getBean(TicketWorkflowService.class);
        var command = recurrence(passed, "ev_recurrence_rollback");
        jdbc.execute("""
                ALTER TABLE resolve.ticket_recurrences ADD CONSTRAINT recurrence_test_failure
                    CHECK (evidence_ref <> 'ev_recurrence_rollback') NOT VALID
                """);
        try {
            assertThrows(DataIntegrityViolationException.class,
                    () -> workflow.reopen(sample.verifier(), sample.ticket(), command));
        } finally {
            jdbc.execute("ALTER TABLE resolve.ticket_recurrences DROP CONSTRAINT recurrence_test_failure");
        }
        assertEquals("RESOLVED:3:" + FINDING, ticketState(sample));
        assertEquals(1, transitions(sample, "IN_PROGRESS"));
        assertEquals(0, recurrences(sample));
        assertFalse(workflow.reopen(sample.verifier(), sample.ticket(), command).replayed());
        assertEquals("IN_PROGRESS:4:" + FINDING, ticketState(sample));
        assertEquals(1, recurrences(sample));
    }

    @Test
    void riskAcceptanceExpiresIndependentlyOfVerifiedResolution() throws Exception {
        var sample = sample();
        var verifiedSample = sample();
        resolve(verifiedSample);
        UUID tenant = sample.assignee().tenantId();
        var approver = member(tenant, TenantRole.RISK_APPROVER);
        var starts = Instant.parse("2026-11-26T00:00:00Z");
        var expires = starts.plusSeconds(3600);
        var risk = riskAt(starts);
        var command = exceptionFor(sample, expires);
        String originalSla = importedSla(sample);
        assertTrue(context.getBeansOfType(RiskAcceptanceService.class).isEmpty());
        assertFalse(risk.hasActiveException(approver, sample.ticket()));

        var receipt = risk.accept(approver, sample.ticket(), command);
        var expected = new RiskAcceptance(sample.ticket(), command.acceptanceId(), 1L,
                approver.principalId(), sample.assignee().principalId(), starts, expires);
        assertEquals(new RiskAcceptance.Receipt(expected, false), receipt);
        assertEquals(new RiskAcceptance.Receipt(expected, true), risk.accept(approver, sample.ticket(), command));
        assertEquals(expires, receipt.acceptance().recertificationDueAt());
        assertFalse(riskAt(starts.minusSeconds(1)).hasActiveException(approver, sample.ticket()));
        assertTrue(risk.hasActiveException(approver, sample.ticket()));
        assertTrue(riskAt(expires.minusNanos(1_000)).hasActiveException(approver, sample.ticket()));
        assertFalse(riskAt(expires).hasActiveException(approver, sample.ticket()));
        assertFalse(riskAt(expires.plusSeconds(1)).hasActiveException(approver, sample.ticket()));
        assertEquals(1, riskRecords(sample));
        assertEquals(1, riskAudit(sample));
        assertEquals(0, transitions(sample, "RESOLVED"));
        assertEquals("IN_PROGRESS:1:" + FINDING, ticketState(sample));
        assertEquals("RESOLVED:3:" + FINDING, ticketState(verifiedSample));
        assertEquals(1, transitions(verifiedSample, "RESOLVED"));
        assertEquals(originalSla, importedSla(sample));
        assertEquals(command.reason(), jdbc.queryForObject("""
                SELECT reason FROM resolve.risk_acceptances
                WHERE tenant_id = ? AND ticket_id = ? AND acceptance_id = ?
                """, String.class, tenant, sample.ticket(), command.acceptanceId()));

        var renewal = riskAt(expires);
        var newCommand = exceptionFor(sample, expires.plusSeconds(3600));
        assertFalse(renewal.accept(approver, sample.ticket(), newCommand).replayed());
        assertTrue(renewal.hasActiveException(approver, sample.ticket()));
        service.submit(sample.assignee(), sample.ticket(), request(sample.verifier()));
        assertFalse(renewal.hasActiveException(approver, sample.ticket()));
        assertEquals(2, riskRecords(sample));
        assertEquals(2, riskAudit(sample));
    }

    @Test
    void invalidRiskAcceptanceLeavesTheTicketAndAuditUnchanged(CapturedOutput output) throws Exception {
        var sample = sample();
        var foreign = sample();
        var starts = Instant.parse("2026-11-26T00:00:00Z");
        var risk = riskAt(starts);
        UUID tenant = sample.assignee().tenantId();
        var approver = member(tenant, TenantRole.RISK_APPROVER);
        var foreignApprover = member(foreign.assignee().tenantId(), TenantRole.RISK_APPROVER);
        var valid = exceptionFor(sample, starts.plusSeconds(3600));

        for (var actor : new SessionPrincipal[] {null, sample.assignee(), foreignApprover}) {
            assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                    () -> risk.accept(actor, sample.ticket(), valid)).getMessage());
        }
        assertEquals("INVALID_RISK_COMMAND", assertThrows(IllegalArgumentException.class,
                () -> risk.accept(approver, sample.ticket(), null)).getMessage());
        for (String reason : new String[] {"", "  ", "too short", "Synthetic <markup> reason"}) {
            assertEquals("INVALID_RISK_COMMAND", assertThrows(IllegalArgumentException.class,
                    () -> new RiskAcceptance.Command(RiskAcceptance.VERSION, UUID.randomUUID(), 1L,
                            valid.ownerId(), reason, valid.expiresAt())).getMessage());
        }
        for (Instant expiry : new Instant[] {starts.minusSeconds(1), starts,
                starts.plus(RiskAcceptance.MAX_DURATION).plusSeconds(1)}) {
            assertEquals("RISK_EXPIRY_OUT_OF_RANGE", assertThrows(IllegalArgumentException.class,
                    () -> risk.accept(approver, sample.ticket(), exceptionFor(sample, expiry))).getMessage());
        }
        var wrongOwner = new RiskAcceptance.Command(RiskAcceptance.VERSION, UUID.randomUUID(), 1L,
                foreign.assignee().principalId(), valid.reason(), valid.expiresAt());
        assertEquals(HttpStatus.CONFLICT, assertThrows(ResponseStatusException.class,
                () -> risk.accept(approver, sample.ticket(), wrongOwner)).getStatusCode());
        jdbc.update("UPDATE resolve.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                tenant, approver.principalId());
        assertEquals(HttpStatus.UNAUTHORIZED, assertThrows(ResponseStatusException.class,
                () -> risk.accept(approver, sample.ticket(), valid)).getStatusCode());
        var replacement = member(tenant, TenantRole.RISK_APPROVER);
        assertFalse(risk.hasActiveException(replacement, sample.ticket()));
        assertEquals("IN_PROGRESS:1:" + FINDING, ticketState(sample));
        assertEquals(0, riskRecords(sample));
        assertEquals(0, riskAudit(sample));
        var diagnostics = output.getAll().lines().filter(line -> line.contains("Risk exception denied")).toList();
        assertTrue(diagnostics.stream().anyMatch(line -> line.endsWith("RISK_EXPIRY_OUT_OF_RANGE")));
        assertTrue(diagnostics.stream().anyMatch(line -> line.endsWith("RESOURCE_UNAVAILABLE")));
        assertFalse(diagnostics.stream().anyMatch(line -> line.contains(sample.ticket().toString())
                || line.contains(tenant.toString()) || line.contains(valid.reason())));
    }

    @Test
    void competingRiskApprovalsWriteOneAuditAndKeepTheAcceptedHistoryImmutable() throws Exception {
        var sample = sample();
        var starts = Instant.parse("2026-11-26T00:00:00Z");
        var risk = riskAt(starts);
        var approver = member(sample.assignee().tenantId(), TenantRole.RISK_APPROVER);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            Callable<Boolean> accept = () -> {
                start.await();
                try {
                    return !risk.accept(approver, sample.ticket(),
                            exceptionFor(sample, starts.plusSeconds(3600))).replayed();
                } catch (ResponseStatusException conflict) {
                    assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
                    return false;
                }
            };
            var left = executor.submit(accept);
            var right = executor.submit(accept);
            start.countDown();
            assertTrue(left.get(10, TimeUnit.SECONDS) ^ right.get(10, TimeUnit.SECONDS));
        }
        assertTrue(risk.hasActiveException(approver, sample.ticket()));
        assertEquals(1, riskRecords(sample));
        assertEquals(1, riskAudit(sample));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE resolve.risk_acceptances SET reason = 'Another synthetic reason' WHERE ticket_id = ?
                """, sample.ticket()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.execute("TRUNCATE resolve.risk_acceptances"));
        assertFalse(riskAt(starts.plusSeconds(3600)).hasActiveException(approver, sample.ticket()));
        assertEquals("IN_PROGRESS:1:" + FINDING, ticketState(sample));
    }

    @Test
    void riskPersistenceFailureRollsBackTheAuditAndCanBeRetried() throws Exception {
        var sample = sample();
        var starts = Instant.parse("2026-11-26T00:00:00Z");
        var risk = riskAt(starts);
        var approver = member(sample.assignee().tenantId(), TenantRole.RISK_APPROVER);
        var command = exceptionFor(sample, starts.plusSeconds(3600));
        jdbc.execute("""
                ALTER TABLE resolve.risk_acceptances ADD CONSTRAINT risk_test_failure
                    CHECK (reason <> 'Temporary synthetic maintenance exception.') NOT VALID
                """);
        try {
            assertThrows(DataIntegrityViolationException.class,
                    () -> risk.accept(approver, sample.ticket(), command));
        } finally {
            jdbc.execute("ALTER TABLE resolve.risk_acceptances DROP CONSTRAINT risk_test_failure");
        }
        assertEquals(0, riskAudit(sample));
        assertEquals(0, riskRecords(sample));
        assertFalse(risk.hasActiveException(approver, sample.ticket()));
        assertFalse(risk.accept(approver, sample.ticket(), command).replayed());
        assertEquals(1, riskAudit(sample));
        assertEquals(1, riskRecords(sample));
    }

    private static RiskAcceptanceService riskAt(Instant instant) {
        return new RiskAcceptanceService(jdbc, context.getBean(ActiveMembership.class),
                context.getBean(TransactionTemplate.class), Clock.fixed(instant, ZoneOffset.UTC));
    }

    private static RiskAcceptance.Command exceptionFor(Sample sample, Instant expiry) {
        return new RiskAcceptance.Command(RiskAcceptance.VERSION, UUID.randomUUID(), 1L,
                sample.assignee().principalId(), "Temporary synthetic maintenance exception.", expiry);
    }

    private static int riskRecords(Sample sample) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM resolve.risk_acceptances WHERE tenant_id = ? AND ticket_id = ?
                """, Integer.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static int riskAudit(Sample sample) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM resolve.audit_events WHERE tenant_id = ? AND ticket_id = ?
                    AND event_type = 'RISK_EXCEPTION_RECORDED'
                """, Integer.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static Verification resolve(Sample sample) {
        var request = service.submit(sample.assignee(), sample.ticket(), request(sample.verifier())).request();
        return service.recordVerification(sample.verifier(), sample.ticket(),
                verdict(request, Verification.Outcome.PASSED)).verification();
    }

    private static TicketRecurrence.Command recurrence(Verification passed, String evidence) {
        return new TicketRecurrence.Command(TicketRecurrence.VERSION, UUID.randomUUID(),
                passed.verificationId(), passed.revision(), evidence);
    }

    private static int recurrences(Sample sample) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM resolve.ticket_recurrences WHERE tenant_id = ? AND ticket_id = ?
                """, Integer.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static String importedSla(Sample sample) {
        return jdbc.queryForObject("""
                SELECT r.import_batch_id || ':' || r.asset_ref || ':' || r.due_at || ':' || r.source_policy_version
                FROM resolve.tickets t
                JOIN resolve.source_import_records r USING (tenant_id, import_batch_id, source_finding_id)
                WHERE t.tenant_id = ? AND t.ticket_id = ? AND r.asset_ref = t.binding_asset_ref
                """, String.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static boolean verifyAfter(CountDownLatch start, Sample sample, Verification.Command command)
            throws InterruptedException {
        start.await();
        try {
            return !service.recordVerification(sample.verifier(), sample.ticket(), command).replayed();
        } catch (ResponseStatusException conflict) {
            assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
            return false;
        }
    }

    private static Verification.Command verdict(RetestRequest submission, Verification.Outcome outcome) {
        return verdict(submission, outcome, "ev_retest_01");
    }

    private static Verification.Command verdict(RetestRequest submission, Verification.Outcome outcome,
            String evidenceRef) {
        return new Verification.Command(Verification.VERSION, UUID.randomUUID(), submission.requestId(),
                submission.revision(), Verification.Method.RETEST_REPORT, submission.submittedAt(), outcome,
                evidenceRef, Verification.POLICY_VERSION);
    }

    private static int verifications(Sample sample) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM resolve.verifications WHERE tenant_id = ? AND ticket_id = ?
                """, Integer.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static boolean submitAfter(CountDownLatch start, Sample sample, RetestRequest.Command command)
            throws InterruptedException {
        start.await();
        try {
            return !service.submit(sample.assignee(), sample.ticket(), command).replayed();
        } catch (ResponseStatusException conflict) {
            assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
            return false;
        }
    }

    private static int transitions(Sample sample, String state) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM resolve.audit_events WHERE tenant_id = ? AND ticket_id = ? AND to_state = ?
                """, Integer.class, sample.assignee().tenantId(), sample.ticket(), state);
    }

    private static String ticketState(Sample sample) {
        return jdbc.queryForObject("""
                SELECT state || ':' || revision || ':' || source_finding_id FROM resolve.tickets
                WHERE tenant_id = ? AND ticket_id = ?
                """, String.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static String audit(Sample sample, UUID requestId) {
        return jdbc.queryForObject("""
                SELECT from_state || ':' || to_state || ':' || revision_after || ':' || actor_principal_id
                FROM resolve.audit_events WHERE tenant_id = ? AND ticket_id = ? AND request_id = ?
                """, String.class, sample.assignee().tenantId(), sample.ticket(), requestId);
    }

    private static int requests(Sample sample) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM resolve.retest_requests WHERE tenant_id = ? AND ticket_id = ?
                """, Integer.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static RetestRequest.Command request(SessionPrincipal verifier) {
        return new RetestRequest.Command(RetestRequest.VERSION, UUID.randomUUID(), 1L,
                verifier.principalId(), "ev_fix_01");
    }

    private static Sample sample() throws Exception {
        UUID tenant = UUID.randomUUID();
        jdbc.update("INSERT INTO resolve.tenants (tenant_id, tenant_key) VALUES (?, ?)", tenant, tenant.toString());
        var assignee = member(tenant, TenantRole.ADMINISTRATOR);
        var verifier = member(tenant, TenantRole.VERIFIER);
        var asset = context.getBean(AssetIdentityService.class).create(assignee,
                "inventory:" + UUID.randomUUID(), "Synthetic retest asset", "test");
        String input = inputFor(tenant);
        var imported = context.getBean(TaskImportService.class).importValidatedInternal(
                tenant, "rescore.provisional", input);
        var source = new SourceRevision(imported.importBatchId(), FINDING, "CMDB:asset-001");
        context.getBean(AssetFindingService.class).associate(assignee, asset.assetId(), source);
        UUID ticket = context.getBean(TicketCreationService.class).create(assignee, asset.assetId(), source).ticketId();
        context.getBean(TicketWorkflowService.class).transition(assignee, ticket, State.TRIAGE, State.IN_PROGRESS);
        return new Sample(assignee, verifier, ticket);
    }

    private static String inputFor(UUID tenant) throws Exception {
        return Files.readString(Path.of("../contracts/fixtures/session-13/import-sla-valid.json"))
                .replace("11111111-1111-4111-8111-111111111111", tenant.toString());
    }

    private static SessionPrincipal member(UUID tenant, TenantRole role) {
        UUID id = UUID.randomUUID();
        String hash = "$2a$12$" + "x".repeat(53);
        jdbc.update("INSERT INTO resolve.principals (principal_id, login_name, password_hash) VALUES (?, ?, ?)",
                id, id.toString(), hash);
        jdbc.update("INSERT INTO resolve.memberships (tenant_id, principal_id, role, active) VALUES (?, ?, ?, true)",
                tenant, id, role.name());
        return new SessionPrincipal(id, tenant, id.toString(), hash, role);
    }

    private record Sample(SessionPrincipal assignee, SessionPrincipal verifier, UUID ticket) {
    }
}
