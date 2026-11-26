package io.muzoo.ssc.patchit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.patchit.PatchItApplication;
import io.muzoo.ssc.patchit.domain.AssetFindingLink.SourceRevision;
import io.muzoo.ssc.patchit.domain.RetestRequest;
import io.muzoo.ssc.patchit.domain.Ticket.State;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

@EnabledIfEnvironmentVariable(named = "PATCHIT_RETEST_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/patchit_test_session15_[a-z0-9]+")
class RetestDatabaseTest {
    private static final UUID FINDING = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static RetestService service;

    @BeforeAll
    static void start() throws Exception {
        String url = System.getenv("PATCHIT_RETEST_TEST_DATABASE_URL");
        String password = UUID.randomUUID().toString();
        try (var connection = DriverManager.getConnection(url, "patchit_test", password);
                var statement = connection.createStatement();
                var rows = statement.executeQuery("SELECT to_regnamespace('patchit') IS NULL")) {
            assertTrue(rows.next() && rows.getBoolean(1), "Database must be fresh and disposable");
        }
        context = SpringApplication.run(PatchItApplication.class,
                "--spring.datasource.url=" + url, "--spring.datasource.username=patchit_test",
                "--spring.datasource.password=" + password,
                "--spring.datasource.hikari.data-source-properties.socketTimeout=10",
                "--APP_SESSION_SECRET=" + UUID.randomUUID(), "--APP_CORS_ORIGINS=http://127.0.0.1",
                "--server.address=127.0.0.1", "--server.port=0",
                "--patchit.asset-management.internal-enabled=true", "--patchit.import.internal-enabled=true",
                "--patchit.ticket-workflow.internal-enabled=true",
                "--logging.level.io.muzoo.ssc.patchit.service.RetestService=DEBUG");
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

    private static String ticketState(Sample sample) {
        return jdbc.queryForObject("""
                SELECT state || ':' || revision || ':' || source_finding_id FROM patchit.tickets
                WHERE tenant_id = ? AND ticket_id = ?
                """, String.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static String audit(Sample sample, UUID requestId) {
        return jdbc.queryForObject("""
                SELECT from_state || ':' || to_state || ':' || revision_after || ':' || actor_principal_id
                FROM patchit.audit_events WHERE tenant_id = ? AND ticket_id = ? AND request_id = ?
                """, String.class, sample.assignee().tenantId(), sample.ticket(), requestId);
    }

    private static int requests(Sample sample) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM patchit.retest_requests WHERE tenant_id = ? AND ticket_id = ?
                """, Integer.class, sample.assignee().tenantId(), sample.ticket());
    }

    private static RetestRequest.Command request(SessionPrincipal verifier) {
        return new RetestRequest.Command(RetestRequest.VERSION, UUID.randomUUID(), 1L,
                verifier.principalId(), "ev_fix_01");
    }

    private static Sample sample() throws Exception {
        UUID tenant = UUID.randomUUID();
        jdbc.update("INSERT INTO patchit.tenants (tenant_id, tenant_key) VALUES (?, ?)", tenant, tenant.toString());
        var assignee = member(tenant, TenantRole.ADMINISTRATOR);
        var verifier = member(tenant, TenantRole.VERIFIER);
        var asset = context.getBean(AssetIdentityService.class).create(assignee,
                "inventory:" + UUID.randomUUID(), "Synthetic retest asset", "test");
        String input = Files.readString(Path.of("../contracts/fixtures/session-13/import-sla-valid.json"))
                .replace("11111111-1111-4111-8111-111111111111", tenant.toString());
        var imported = context.getBean(TaskImportService.class).importValidatedInternal(
                tenant, "judgeit.provisional", input);
        var source = new SourceRevision(imported.importBatchId(), FINDING, "CMDB:asset-001");
        context.getBean(AssetFindingService.class).associate(assignee, asset.assetId(), source);
        UUID ticket = context.getBean(TicketCreationService.class).create(assignee, asset.assetId(), source).ticketId();
        context.getBean(TicketWorkflowService.class).transition(assignee, ticket, State.TRIAGE, State.IN_PROGRESS);
        return new Sample(assignee, verifier, ticket);
    }

    private static SessionPrincipal member(UUID tenant, TenantRole role) {
        UUID id = UUID.randomUUID();
        String hash = "$2a$12$" + "x".repeat(53);
        jdbc.update("INSERT INTO patchit.principals (principal_id, login_name, password_hash) VALUES (?, ?, ?)",
                id, id.toString(), hash);
        jdbc.update("INSERT INTO patchit.memberships (tenant_id, principal_id, role, active) VALUES (?, ?, ?, true)",
                tenant, id, role.name());
        return new SessionPrincipal(id, tenant, id.toString(), hash, role);
    }

    private record Sample(SessionPrincipal assignee, SessionPrincipal verifier, UUID ticket) {
    }
}
