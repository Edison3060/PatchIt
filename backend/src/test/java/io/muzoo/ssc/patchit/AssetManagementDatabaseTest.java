package io.muzoo.ssc.patchit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.patchit.domain.AssetFindingLink;
import io.muzoo.ssc.patchit.domain.AssetFindingLink.SourceRevision;
import io.muzoo.ssc.patchit.domain.AssetOwnership;
import io.muzoo.ssc.patchit.domain.AssetOwnership.Classification;
import io.muzoo.ssc.patchit.domain.AssetOwnership.Status;
import io.muzoo.ssc.patchit.domain.AssetRetirement;
import io.muzoo.ssc.patchit.domain.RetestRequest;
import io.muzoo.ssc.patchit.domain.Ticket;
import io.muzoo.ssc.patchit.domain.Ticket.CreationOutcome;
import io.muzoo.ssc.patchit.domain.Ticket.State;
import io.muzoo.ssc.patchit.domain.TicketActivity;
import io.muzoo.ssc.patchit.domain.TicketActivity.Command;
import io.muzoo.ssc.patchit.domain.TicketActivity.Kind;
import io.muzoo.ssc.patchit.domain.Verification;
import io.muzoo.ssc.patchit.ingest.TaskParser;
import io.muzoo.ssc.patchit.repository.AuditService;
import io.muzoo.ssc.patchit.repository.TenantScopedRepository;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import io.muzoo.ssc.patchit.service.AssetFindingService;
import io.muzoo.ssc.patchit.service.AssetIdentityService;
import io.muzoo.ssc.patchit.service.AssetLifecycleService;
import io.muzoo.ssc.patchit.service.AssetService;
import io.muzoo.ssc.patchit.service.ImportedSlaService;
import io.muzoo.ssc.patchit.service.RetestService;
import io.muzoo.ssc.patchit.service.TaskImportService;
import io.muzoo.ssc.patchit.service.TicketActivityService;
import io.muzoo.ssc.patchit.service.TicketCreationService;
import io.muzoo.ssc.patchit.service.TicketWorkflowService;
import io.muzoo.ssc.patchit.service.TicketWorkflowService.Transition;
import io.muzoo.ssc.patchit.service.TicketWorkflowService.TransitionCommand;
import io.muzoo.ssc.patchit.service.TicketWorkflowService.TransitionReceipt;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.web.server.servlet.context.ServletWebServerApplicationContext;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@EnabledIfEnvironmentVariable(named = "PATCHIT_ASSET_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/patchit_test_session09_[a-z0-9]+")
class AssetManagementDatabaseTest {
    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static AssetIdentityService identity;
    private static AssetService assets;

    @BeforeAll
    static void start() throws Exception {
        String url = System.getenv("PATCHIT_ASSET_TEST_DATABASE_URL");
        String user = "patchit_test";
        String password = UUID.randomUUID().toString();
        try (var connection = DriverManager.getConnection(url, user, password);
                var statement = connection.createStatement();
                var rows = statement.executeQuery("SELECT to_regnamespace('patchit') IS NULL")) {
            assertTrue(rows.next() && rows.getBoolean(1), "Database must be fresh and disposable");
        }
        context = SpringApplication.run(PatchItApplication.class,
                "--spring.datasource.url=" + url, "--spring.datasource.username=" + user,
                "--spring.datasource.password=" + password,
                "--spring.datasource.hikari.data-source-properties.socketTimeout=10",
                "--APP_SESSION_SECRET=" + UUID.randomUUID(), "--APP_CORS_ORIGINS=http://127.0.0.1",
                "--server.address=127.0.0.1", "--server.port=0",
                "--patchit.asset-management.internal-enabled=true", "--patchit.import.internal-enabled=true",
                "--patchit.ticket-workflow.internal-enabled=true", "--patchit.ticket-preview.enabled=true",
                "--patchit.sla-provenance.internal-enabled=true", "--patchit.asset-preview.enabled=true",
                "--logging.level.io.muzoo.ssc.patchit.service.TicketWorkflowService=DEBUG",
                "--logging.level.io.muzoo.ssc.patchit.web.TicketPreviewController=DEBUG",
                "--logging.level.io.muzoo.ssc.patchit.web.AssetPreviewController=DEBUG",
                "--logging.level.io.muzoo.ssc.patchit.service.TaskImportService=DEBUG");
        jdbc = context.getBean(JdbcTemplate.class);
        identity = context.getBean(AssetIdentityService.class);
        assertTrue(AopUtils.isAopProxy(identity));
        assets = context.getBean(AssetService.class);
        assertTrue(AopUtils.isAopProxy(assets));
    }

    @AfterAll
    static void stop() {
        if (context != null) {
            context.close();
        }
    }

    @Test
    void createsAliasesAndRenamesWithoutChangingIdentity() {
        SessionPrincipal admin = newAdmin();
        var created = identity.create(admin, "inventory:opaque-42", "Billing", "production");
        assertEquals(admin.tenantId(), created.tenantId());
        assertEquals("inventory:opaque-42", created.externalKey());
        assertEquals("production", created.environment());
        assertEquals(List.of(), created.aliases());
        assertEquals(created.createdAt(), created.updatedAt());
        var aliased = identity.addAlias(admin, created.assetId(), "billing-old");
        assertEquals(List.of("billing-old"), aliased.aliases());
        assertTrue(!aliased.updatedAt().isBefore(created.updatedAt()));
        var renamed = identity.rename(admin, created.assetId(), "Billing production");
        assertEquals(renamed, identity.get(admin, created.assetId()));
        assertEquals(created.assetId(), renamed.assetId());
        assertEquals(created.externalKey(), renamed.externalKey());
        assertEquals(created.createdAt(), renamed.createdAt());
        assertTrue(!renamed.updatedAt().isBefore(aliased.updatedAt()));
        assertEquals("Billing production", renamed.displayLabel());
        assertEquals(renamed, identity.rename(admin, created.assetId(), renamed.displayLabel()));
        assertEquals(List.of("ALIAS_ADDED", "CREATED", "RENAMED"), jdbc.queryForList("""
                SELECT event_type FROM patchit.asset_identity_events
                WHERE tenant_id = ? AND asset_id = ? AND actor_principal_id = ? ORDER BY event_type
                """, String.class, admin.tenantId(), created.assetId(), admin.principalId()));
    }

    @Test
    void rejectsIdentityCollisionsAndForeignReferencesWithoutChangingAssets() throws Exception {
        var admin = newAdmin();
        var foreign = newAdmin();
        var first = identity.create(admin, "opaque:1", "First", "production");
        var second = identity.create(admin, "opaque:2", "Second", "production");
        var other = identity.create(foreign, "opaque:1", "Foreign", "production");
        var duplicate = assertThrows(IllegalArgumentException.class,
                () -> identity.create(admin, "opaque:1", "Duplicate", "production"));
        assertEquals("Asset key is unavailable", duplicate.getMessage());

        try (var workers = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var left = workers.submit(() -> claimAlias(start, admin, first.assetId()));
            var right = workers.submit(() -> claimAlias(start, admin, second.assetId()));
            start.countDown();
            assertEquals(1, left.get(10, TimeUnit.SECONDS) + right.get(10, TimeUnit.SECONDS));
        }

        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> identity.addAlias(admin, other.assetId(), "hidden")).getMessage());
        assertEquals(other, identity.get(foreign, other.assetId()));
        assertEquals(List.of("same-alias"), identity.addAlias(foreign, other.assetId(), "same-alias").aliases());
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE patchit.assets SET external_key = 'different' WHERE tenant_id = ? AND asset_id = ?
                """, admin.tenantId(), first.assetId()));
        assertEquals("opaque:1", identity.get(admin, first.assetId()).externalKey());
        assertEquals(2, jdbc.queryForObject("SELECT count(*) FROM patchit.assets WHERE tenant_id = ?",
                Integer.class, admin.tenantId()));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM patchit.asset_aliases WHERE tenant_id = ?",
                Integer.class, admin.tenantId()));
        assertEquals(3, jdbc.queryForObject("""
                SELECT count(*) FROM patchit.asset_identity_events WHERE tenant_id = ?
                """, Integer.class, admin.tenantId()));
    }

    @Test
    void rollsBackAliasAndTimestampWhenAuditCannotBeWritten() {
        var admin = newAdmin();
        var before = identity.create(admin, "opaque:before", "Original", "production");
        jdbc.execute("""
                ALTER TABLE patchit.asset_identity_events ADD CONSTRAINT session09_fail_alias_audit
                CHECK (event_type <> 'ALIAS_ADDED' OR asset_id <> '%s'::uuid)
                """.formatted(before.assetId()));
        assertThrows(DataIntegrityViolationException.class,
                () -> identity.addAlias(admin, before.assetId(), "rolled-back"));
        assertEquals(before, identity.get(admin, before.assetId()));
        assertEquals(1, jdbc.queryForObject("""
                SELECT count(*) FROM patchit.asset_identity_events WHERE tenant_id = ? AND asset_id = ?
                """, Integer.class, admin.tenantId(), before.assetId()));
    }

    @Test
    void transfersTeamWithCompleteHistoryAndPreservesTicketProvenance() {
        var admin = newAdmin();
        var asset = identity.create(admin, "opaque:owned", "Scoped billing", "production");
        var firstTeam = newTeam(admin.tenantId());
        var destination = newTeam(admin.tenantId());
        var batch = UUID.randomUUID();
        var ticket = UUID.randomUUID();
        var finding = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO patchit.import_batches
                    (tenant_id, import_batch_id, source_issuer, source_export_id, source_schema_version)
                VALUES (?, ?, 'judgeit.synthetic', ?, 'synthetic/0')
                """, admin.tenantId(), batch, UUID.randomUUID());
        jdbc.update("""
                INSERT INTO patchit.tickets
                    (tenant_id, asset_id, ticket_id, import_batch_id, source_issuer, source_finding_id)
                VALUES (?, ?, ?, ?, 'judgeit.synthetic', ?)
                """, admin.tenantId(), asset.assetId(), ticket, batch, finding);

        assertTrue(assets.getOwnership(admin, asset.assetId()).isEmpty());
        assets.transferOwnership(admin, asset.assetId(), firstTeam, Classification.INTERNAL, Status.ACTIVE);
        var expected = new AssetOwnership(admin.tenantId(), asset.assetId(), destination,
                Classification.RESTRICTED, Status.INACTIVE);
        assertEquals(expected, assets.transferOwnership(admin, asset.assetId(), destination,
                Classification.RESTRICTED, Status.INACTIVE));
        assertEquals(expected, assets.getOwnership(admin, asset.assetId()).orElseThrow());
        assertEquals(expected, assets.transferOwnership(admin, asset.assetId(), destination,
                Classification.RESTRICTED, Status.INACTIVE));
        assertEquals(List.of(firstTeam, "INTERNAL", "ACTIVE", "RESTRICTED", "INACTIVE", admin.principalId()),
                jdbc.queryForObject("""
                        SELECT previous_team_id, previous_classification, previous_status,
                               new_classification, new_status, actor_principal_id
                        FROM patchit.asset_ownership_events WHERE tenant_id = ? AND asset_id = ? AND new_team_id = ?
                        """, (rs, row) -> List.of(rs.getObject(1), rs.getString(2), rs.getString(3),
                                rs.getString(4), rs.getString(5), rs.getObject(6)),
                        admin.tenantId(), asset.assetId(), destination));
        assertEquals(2, ownershipEvents(admin, asset.assetId()));
        assertEquals(List.of(asset.assetId(), finding, "TRIAGE", batch, "judgeit.synthetic"),
                jdbc.queryForObject("""
                        SELECT asset_id, source_finding_id, state, import_batch_id, source_issuer
                        FROM patchit.tickets WHERE tenant_id = ? AND ticket_id = ?
                        """, (rs, row) -> List.of(rs.getObject(1), rs.getObject(2), rs.getString(3),
                                rs.getObject(4), rs.getString(5)), admin.tenantId(), ticket));
        assertEquals(admin.principalId(), jdbc.queryForObject("""
                SELECT owner_principal_id FROM patchit.assets WHERE tenant_id = ? AND asset_id = ?
                """, UUID.class, admin.tenantId(), asset.assetId()));
    }

    @Test
    void deniesUnprivilegedAndForeignOwnershipChanges() throws Exception {
        var admin = newAdmin();
        var foreignAdmin = newAdmin();
        var member = newMember(admin.tenantId(), TenantRole.TEAM_MEMBER);
        var asset = identity.create(admin, "opaque:guarded", "Source", "production");
        var foreignAsset = identity.create(foreignAdmin, "opaque:foreign", "Foreign", "production");
        var oldTeam = newTeam(admin.tenantId());
        var newTeam = newTeam(admin.tenantId());
        var foreignTeam = newTeam(foreignAdmin.tenantId());
        var current = assets.transferOwnership(admin, asset.assetId(), oldTeam, Classification.INTERNAL, Status.ACTIVE);

        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> assets.transferOwnership(member, asset.assetId(), newTeam,
                        Classification.INTERNAL, Status.ACTIVE)).getMessage());
        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> assets.transferOwnership(admin, foreignAsset.assetId(), newTeam,
                        Classification.INTERNAL, Status.ACTIVE)).getMessage());
        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> assets.transferOwnership(admin, asset.assetId(), foreignTeam,
                        Classification.INTERNAL, Status.ACTIVE)).getMessage());
        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> assets.getOwnership(admin, foreignAsset.assetId())).getMessage());

        var revoked = newMember(admin.tenantId(), TenantRole.ADMINISTRATOR);
        jdbc.update("UPDATE patchit.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                admin.tenantId(), revoked.principalId());
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> assets.transferOwnership(revoked, asset.assetId(), newTeam,
                        Classification.INTERNAL, Status.ACTIVE)).getStatusCode().value());

        var disabledIdentity = new AssetIdentityService(jdbc, context.getBean(ActiveMembership.class), false);
        assertThrows(SecurityException.class, () -> new AssetService(jdbc, disabledIdentity)
                .transferOwnership(admin, asset.assetId(), newTeam, Classification.INTERNAL, Status.ACTIVE));

        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE patchit.assets SET owner_team_id = ? WHERE tenant_id = ? AND asset_id = ?
                """, foreignTeam, admin.tenantId(), asset.assetId()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                DELETE FROM patchit.asset_ownership_events WHERE tenant_id = ? AND asset_id = ?
                """, admin.tenantId(), asset.assetId()));

        int port = ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        try (var client = HttpClient.newHttpClient()) {
            var request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/assets/" + asset.assetId()))
                    .timeout(Duration.ofSeconds(5))
                    .method("PATCH", HttpRequest.BodyPublishers.ofString("{}")).header("Content-Type", "application/json")
                    .build();
            var response = client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(401, response.statusCode());
            assertTrue(!response.body().contains(foreignTeam.toString()));
            assertTrue(!response.body().contains("ownerTeamId"));
        }

        assertEquals(current, assets.getOwnership(admin, asset.assetId()).orElseThrow());
        assertEquals(foreignAsset, identity.get(foreignAdmin, foreignAsset.assetId()));
        assertEquals(1, ownershipEvents(admin, asset.assetId()));
        assertEquals(0, ownershipEvents(foreignAdmin, foreignAsset.assetId()));
    }

    @Test
    void rollsBackOwnershipAndTimestampWhenAuditFails() {
        var admin = newAdmin();
        var asset = identity.create(admin, "opaque:rollback", "Source", "production");
        var previous = assets.transferOwnership(admin, asset.assetId(), newTeam(admin.tenantId()),
                Classification.INTERNAL, Status.ACTIVE);
        var before = identity.get(admin, asset.assetId());
        var rejected = newTeam(admin.tenantId());
        jdbc.execute("""
                ALTER TABLE patchit.asset_ownership_events ADD CONSTRAINT session09_fail_transfer_audit
                CHECK (new_team_id <> '%s'::uuid)
                """.formatted(rejected));
        assertThrows(DataIntegrityViolationException.class, () -> assets.transferOwnership(admin,
                asset.assetId(), rejected, Classification.RESTRICTED, Status.INACTIVE));
        assertEquals(previous, assets.getOwnership(admin, asset.assetId()).orElseThrow());
        assertEquals(before, identity.get(admin, asset.assetId()));
        assertEquals(1, ownershipEvents(admin, asset.assetId()));
    }

    private static int ownershipEvents(SessionPrincipal actor, UUID assetId) {
        return jdbc.queryForObject("""
                SELECT count(*) FROM patchit.asset_ownership_events WHERE tenant_id = ? AND asset_id = ?
                """, Integer.class, actor.tenantId(), assetId);
    }

    private static UUID newTeam(UUID tenant) {
        UUID team = UUID.randomUUID();
        jdbc.update("INSERT INTO patchit.asset_owner_teams (tenant_id, team_id) VALUES (?, ?)", tenant, team);
        return team;
    }

    @Test
    void associatesTwoAssetsWithTheirExactSourceEvidence() throws Exception {
        var reviewer = newAdmin();
        var first = identity.create(reviewer, "inventory:one", "First", "production");
        var second = identity.create(reviewer, "inventory:two", "Second", "production");
        var importer = context.getBean(TaskImportService.class);
        var associations = context.getBean(AssetFindingService.class);
        assertTrue(AopUtils.isAopProxy(associations));
        var raw = twoAssetExport(reviewer.tenantId());
        var imported = importer.importValidatedInternal(reviewer.tenantId(), "judgeit.provisional", raw);
        var finding = UUID.fromString("33333333-3333-4333-8333-333333333333");
        var firstSource = new SourceRevision(imported.importBatchId(), finding, "CMDB:asset-001");
        var secondSource = new SourceRevision(imported.importBatchId(), finding, "CMDB:asset-002");
        var firstLink = associations.associate(reviewer, first.assetId(), firstSource);
        var secondLink = associations.associate(reviewer, second.assetId(), secondSource);

        assertEquals(List.of(UUID.fromString("77777777-7777-4777-8777-777777777777"),
                UUID.fromString("55555555-5555-4555-8555-555555555555")), firstLink.sourceLogIds());
        assertEquals(List.of(UUID.fromString("66666666-6666-4666-8666-666666666666")),
                secondLink.sourceLogIds());
        var parsed = new TaskParser().parse(raw, reviewer.tenantId(), "judgeit.provisional");
        assertEquals(parsed.tasks().get(0).recordSha256(), firstLink.recordSha256());
        assertEquals(parsed.tasks().get(1).recordSha256(), secondLink.recordSha256());
        for (var link : List.of(firstLink, secondLink)) {
            assertEquals(AssetFindingLink.VERSION, link.contractVersion());
            assertEquals(reviewer.tenantId(), link.tenantId());
            assertEquals(reviewer.principalId(), link.reviewedBy());
            assertEquals(imported.exportId(), link.exportId());
            assertEquals(imported.importBatchId(), link.importBatchId());
            assertEquals("judgeit.provisional", link.sourceIssuer());
            assertEquals(finding, link.sourceFindingId());
            assertEquals(link.reviewedAt(), jdbc.queryForObject("""
                    SELECT reviewed_at FROM patchit.asset_finding_links WHERE tenant_id = ? AND asset_id = ?
                    """, java.sql.Timestamp.class, reviewer.tenantId(), link.assetId()).toInstant());
        }
        assertEquals(first.assetId(), firstLink.assetId());
        assertEquals(second.assetId(), secondLink.assetId());
        assertEquals(2, countLinks(reviewer.tenantId()));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM patchit.tickets WHERE tenant_id = ?",
                Integer.class, reviewer.tenantId()));
    }

    @Test
    void rejectsMisattributionAndMakesReplayIdempotent() throws Exception {
        var admin = newAdmin();
        var otherReviewer = newMember(admin.tenantId(), TenantRole.ADMINISTRATOR);
        var foreign = newAdmin();
        var ordinary = newMember(admin.tenantId(), TenantRole.TEAM_MEMBER);
        var asset = identity.create(admin, "inventory:replay", "Owned", "production");
        var foreignAsset = identity.create(foreign, "inventory:replay", "Foreign", "production");
        var importer = context.getBean(TaskImportService.class);
        var association = context.getBean(AssetFindingService.class);
        String raw = twoAssetExport(admin.tenantId());
        var original = importer.importValidatedInternal(admin.tenantId(), "judgeit.provisional", raw);
        var external = importer.importValidatedInternal(foreign.tenantId(), "judgeit.provisional",
                twoAssetExport(foreign.tenantId()));
        UUID finding = UUID.fromString("33333333-3333-4333-8333-333333333333");
        var source = new SourceRevision(original.importBatchId(), finding, "CMDB:asset-001");
        var reviewed = association.associate(admin, asset.assetId(), source);
        assertTrue(importer.importValidatedInternal(admin.tenantId(), "judgeit.provisional", raw).replayed());
        assertEquals(reviewed, association.associate(otherReviewer, asset.assetId(), source));
        assertEquals("Conflicting source association requires review", assertThrows(IllegalStateException.class,
                () -> association.associate(admin, asset.assetId(),
                        new SourceRevision(original.importBatchId(), finding, "CMDB:asset-002"))).getMessage());
        assertThrows(SecurityException.class, () -> association.associate(admin, foreignAsset.assetId(), source));
        assertThrows(SecurityException.class, () -> association.associate(ordinary, asset.assetId(), source));
        var foreignSource = new SourceRevision(external.importBatchId(), finding, "CMDB:asset-001");
        assertThrows(SecurityException.class, () -> association.associate(admin, asset.assetId(), foreignSource));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO patchit.asset_finding_links
                    (tenant_id, asset_id, import_batch_id, source_finding_id, asset_ref, reviewed_by)
                VALUES (?, ?, ?, ?, ?, ?)
                """, admin.tenantId(), asset.assetId(), external.importBatchId(), finding, "CMDB:asset-001",
                admin.principalId()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE patchit.asset_finding_links SET asset_ref = 'CMDB:asset-002'
                WHERE tenant_id = ? AND asset_id = ?
                """, admin.tenantId(), asset.assetId()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                DELETE FROM patchit.asset_finding_links WHERE tenant_id = ? AND asset_id = ?
                """, admin.tenantId(), asset.assetId()));
        assertEquals(1, countLinks(admin.tenantId()));
        assertEquals(0, countLinks(foreign.tenantId()));
        assertEquals(reviewed, association.associate(admin, asset.assetId(), source));
    }

    @Test
    void retainsOpenAndResolvedTicketsAndSourceHistoryAfterRetirement() throws Exception {
        var admin = newAdmin();
        var nextReviewer = newMember(admin.tenantId(), TenantRole.ADMINISTRATOR);
        var asset = identity.create(admin, "inventory:retirement", "Original", "production");
        var history = identity.addAlias(admin, asset.assetId(), "prior-name");
        var assetOwner = assets.transferOwnership(admin, asset.assetId(), newTeam(admin.tenantId()),
                Classification.INTERNAL, Status.ACTIVE);
        var importer = context.getBean(TaskImportService.class);
        var associations = context.getBean(AssetFindingService.class);
        var lifecycle = context.getBean(AssetLifecycleService.class);
        var repository = context.getBean(TenantScopedRepository.class);
        assertTrue(AopUtils.isAopProxy(lifecycle));
        var imported = importer.importValidatedInternal(admin.tenantId(), "judgeit.provisional",
                twoAssetExport(admin.tenantId()));
        var finding = UUID.fromString("33333333-3333-4333-8333-333333333333");
        var source = new SourceRevision(imported.importBatchId(), finding, "CMDB:asset-001");
        var association = associations.associate(admin, asset.assetId(), source);
        UUID closedFinding = UUID.fromString("44444444-4444-4444-8444-444444444444");
        var open = ticket(admin, asset.assetId(), imported.importBatchId(), finding, "TRIAGE");
        String closedExport = twoAssetExport(admin.tenantId())
                .replace("22222222-2222-4222-8222-222222222222", "88888888-8888-4888-8888-888888888888")
                .replace(finding.toString(), closedFinding.toString());
        var closedBatch = importer.importValidatedInternal(admin.tenantId(), "judgeit.provisional", closedExport);
        var closedSource = new SourceRevision(closedBatch.importBatchId(), closedFinding, "CMDB:asset-002");
        var closedAssociation = associations.associate(admin, asset.assetId(), closedSource);
        var resolved = ticket(admin, asset.assetId(), closedBatch.importBatchId(), closedFinding, "RESOLVED");

        assertTrue(lifecycle.retirement(admin, asset.assetId()).isEmpty());
        String reason = "Inventory retirement approved";
        var event = lifecycle.retire(admin, asset.assetId(), reason);
        assertEquals(event, lifecycle.retire(nextReviewer, asset.assetId(), reason));
        assertEquals(event, lifecycle.retirement(nextReviewer, asset.assetId()).orElseThrow());
        assertEquals(AssetRetirement.VERSION, event.contractVersion());
        assertEquals("RETIRED", event.status());
        assertEquals(admin.tenantId(), event.tenantId());
        assertEquals(asset.assetId(), event.assetId());
        assertEquals(admin.principalId(), event.retiredBy());
        assertEquals(reason, event.reason());
        assertEquals(event.retiredAt(), jdbc.queryForObject("""
                SELECT retired_at FROM patchit.asset_retirements WHERE tenant_id = ? AND asset_id = ?
                """, java.sql.Timestamp.class, admin.tenantId(), asset.assetId()).toInstant());
        assertEquals(history.aliases(), identity.get(admin, asset.assetId()).aliases());
        assertEquals(assetOwner, assets.getOwnership(admin, asset.assetId()).orElseThrow());
        assertEquals(association, associations.associate(nextReviewer, asset.assetId(), source));
        assertEquals(closedAssociation, associations.associate(nextReviewer, asset.assetId(), closedSource));
        assertEquals(new TenantScopedRepository.TicketRow(open, asset.assetId(), "TRIAGE"),
                repository.ticket(admin, open).orElseThrow());
        assertEquals(new TenantScopedRepository.TicketRow(resolved, asset.assetId(), "RESOLVED"),
                repository.ticket(admin, resolved).orElseThrow());
        for (var reference : List.of(List.of(open, finding, imported.importBatchId()),
                List.of(resolved, closedFinding, closedBatch.importBatchId()))) {
            assertEquals(List.of(reference.get(1), reference.get(2), "judgeit.provisional"),
                    jdbc.queryForObject("""
                        SELECT source_finding_id, import_batch_id, source_issuer FROM patchit.tickets
                        WHERE tenant_id = ? AND ticket_id = ?
                        """, (rs, row) -> List.of(rs.getObject(1), rs.getObject(2), rs.getString(3)),
                        admin.tenantId(), reference.getFirst()));
        }
    }

    @Test
    void rejectsReidentityAndPreservesOpenTicketAndSourceDeadline() throws Exception {
        var admin = newAdmin();
        var ordinary = newMember(admin.tenantId(), TenantRole.TEAM_MEMBER);
        var other = newAdmin();
        var asset = identity.create(admin, "inventory:old", "Old", "production");
        var unrelated = identity.create(admin, "inventory:unrelated", "Unrelated", "production");
        var importer = context.getBean(TaskImportService.class);
        var associations = context.getBean(AssetFindingService.class);
        var lifecycle = context.getBean(AssetLifecycleService.class);
        var repository = context.getBean(TenantScopedRepository.class);
        var imported = importer.importValidatedInternal(admin.tenantId(), "judgeit.provisional",
                twoAssetExport(admin.tenantId()));
        var finding = UUID.fromString("33333333-3333-4333-8333-333333333333");
        var revision = new SourceRevision(imported.importBatchId(), finding, "CMDB:asset-001");
        var ticket = ticket(admin, asset.assetId(), imported.importBatchId(), finding, "IN_PROGRESS");
        assertThrows(SecurityException.class, () -> lifecycle.retire(other, asset.assetId(), "Foreign request"));
        assertThrows(SecurityException.class, () -> lifecycle.retire(ordinary, asset.assetId(), "Ordinary request"));
        assertThrows(IllegalArgumentException.class, () -> lifecycle.retire(admin, asset.assetId(), " "));
        assertTrue(lifecycle.retirement(admin, asset.assetId()).isEmpty());
        var retired = lifecycle.retire(admin, asset.assetId(), "Inventory retirement approved");
        assertTrue(lifecycle.retirement(other, asset.assetId()).isEmpty());
        assertEquals("Conflicting retirement reason requires review", assertThrows(IllegalStateException.class,
                () -> lifecycle.retire(admin, asset.assetId(), "Changed reason")).getMessage());
        assertThrows(SecurityException.class, () -> associations.associate(admin, asset.assetId(), revision));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                INSERT INTO patchit.asset_finding_links
                    (tenant_id, asset_id, import_batch_id, source_finding_id, asset_ref, reviewed_by)
                VALUES (?, ?, ?, ?, ?, ?)
                """, admin.tenantId(), asset.assetId(), imported.importBatchId(), finding, "CMDB:asset-001",
                admin.principalId()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE patchit.tickets SET asset_id = ? WHERE tenant_id = ? AND ticket_id = ?
                """, unrelated.assetId(), admin.tenantId(), ticket));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                DELETE FROM patchit.asset_retirements WHERE tenant_id = ? AND asset_id = ?
                """, admin.tenantId(), asset.assetId()));
        assertEquals(0, countLinks(admin.tenantId()));
        assertEquals(retired, lifecycle.retirement(admin, asset.assetId()).orElseThrow());
        assertTrue(lifecycle.retirement(admin, unrelated.assetId()).isEmpty());
        assertEquals(new TenantScopedRepository.TicketRow(ticket, asset.assetId(), "IN_PROGRESS"),
                repository.ticket(admin, ticket).orElseThrow());
        assertEquals(java.time.Instant.parse("2026-12-01T00:00:00Z"), jdbc.queryForObject("""
                SELECT due_at FROM patchit.source_import_records
                WHERE tenant_id = ? AND import_batch_id = ? AND source_finding_id = ? AND asset_ref = ?
                """, java.sql.Timestamp.class, admin.tenantId(), imported.importBatchId(),
                finding, revision.assetRef()).toInstant());
    }

    @Test
    void serializesRetirementAndAssociationOnTheSameAsset() throws Exception {
        var admin = newAdmin();
        var reviewer = newMember(admin.tenantId(), TenantRole.ADMINISTRATOR);
        var asset = identity.create(admin, "inventory:race", "Race", "production");
        var lifecycle = context.getBean(AssetLifecycleService.class);
        var associations = context.getBean(AssetFindingService.class);
        var imported = context.getBean(TaskImportService.class).importValidatedInternal(
                admin.tenantId(), "judgeit.provisional", twoAssetExport(admin.tenantId()));
        var finding = UUID.fromString("33333333-3333-4333-8333-333333333333");
        var revision = new SourceRevision(imported.importBatchId(), finding, "CMDB:asset-001");
        try (var tasks = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var retirement = tasks.submit(() -> {
                start.await();
                return lifecycle.retire(admin, asset.assetId(), "Inventory change");
            });
            var association = tasks.submit(() -> {
                start.await();
                try {
                    return Optional.of(associations.associate(reviewer, asset.assetId(), revision));
                } catch (SecurityException denied) {
                    assertEquals("Resource unavailable", denied.getMessage());
                    return Optional.<AssetFindingLink>empty();
                }
            });
            start.countDown();
            var event = retirement.get(10, TimeUnit.SECONDS);
            var result = association.get(10, TimeUnit.SECONDS);
            assertEquals(event, lifecycle.retirement(admin, asset.assetId()).orElseThrow());
            assertEquals(result.isPresent() ? 1 : 0, countLinks(admin.tenantId()));
            if (result.isPresent()) {
                assertEquals(result.orElseThrow(), associations.associate(reviewer, asset.assetId(), revision));
            } else {
                assertThrows(SecurityException.class, () -> associations.associate(reviewer, asset.assetId(), revision));
            }
        }
    }

    @Test
    void createsTicketFromOneExactReviewedPair() throws Exception {
        var admin = newAdmin();
        var reviewer = newMember(admin.tenantId(), TenantRole.ADMINISTRATOR);
        var asset = identity.create(admin, "inventory:ticket", "Ticket asset", "production");
        var revision = bindTicketRevision(admin, asset.assetId(), "22222222-2222-4222-8222-222222222222");
        var service = context.getBean(TicketCreationService.class);
        assertTrue(AopUtils.isAopProxy(service));

        var created = service.create(reviewer, asset.assetId(), revision);
        assertEquals(CreationOutcome.CREATED, created.outcome());
        assertEquals(Ticket.CREATION_VERSION, created.contractVersion());
        assertEquals(State.TRIAGE, created.state());
        assertEquals(admin.tenantId(), created.tenantId());
        assertEquals(admin.principalId(), created.assigneePrincipalId());
        assertEquals(asset.assetId(), created.assetId());
        assertEquals(revision.importBatchId(), created.importBatchId());
        assertEquals(revision.sourceFindingId(), created.sourceFindingId());
        assertEquals(revision.assetRef(), created.assetRef());
        assertEquals("judgeit.provisional", created.sourceIssuer());
        assertNotEquals(revision.sourceFindingId(), created.ticketId());

        assertEquals(1, countTickets(admin.tenantId()));
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(admin.tenantId(), created.ticketId()));
        assertEquals(reviewer.principalId(), jdbc.queryForObject("""
                SELECT actor_principal_id FROM patchit.audit_events WHERE tenant_id = ? AND ticket_id = ?
                """, UUID.class, admin.tenantId(), created.ticketId()));
        assertEquals(new TenantScopedRepository.TicketRow(created.ticketId(), asset.assetId(), "TRIAGE"),
                context.getBean(TenantScopedRepository.class).ticket(admin, created.ticketId()).orElseThrow());
        assertEquals(List.of("77777777-7777-4777-8777-777777777777", "55555555-5555-4555-8555-555555555555"),
                jdbc.queryForList("""
                    SELECT jsonb_array_elements_text(r.source_log_ids)
                    FROM patchit.tickets t JOIN patchit.source_import_records r
                        ON t.tenant_id = r.tenant_id AND t.import_batch_id = r.import_batch_id
                        AND t.source_issuer = r.source_issuer AND t.source_finding_id = r.source_finding_id
                        AND t.binding_asset_ref = r.asset_ref
                    WHERE t.tenant_id = ? AND t.ticket_id = ?
                    """, String.class, admin.tenantId(), created.ticketId()));
        try (var client = HttpClient.newHttpClient()) {
            assertTicketReadback(client, login(client, reviewer), created, State.TRIAGE);
        }
    }

    @Test
    void serializesDuplicateTicketCreationAndRejectsConflictingRevision() throws Exception {
        var owner = newAdmin();
        var reviewer = newMember(owner.tenantId(), TenantRole.ADMINISTRATOR);
        var asset = identity.create(owner, "inventory:ticket-race", "Ticket race", "production");
        var revision = bindTicketRevision(owner, asset.assetId(), "22222222-2222-4222-8222-222222222222");
        var service = context.getBean(TicketCreationService.class);

        Ticket created;
        try (var tasks = Executors.newFixedThreadPool(2)) {
            var start = new CountDownLatch(1);
            var first = tasks.submit(() -> {
                start.await();
                return service.create(owner, asset.assetId(), revision);
            });
            var second = tasks.submit(() -> {
                start.await();
                return service.create(reviewer, asset.assetId(), revision);
            });
            start.countDown();
            var left = first.get(10, TimeUnit.SECONDS);
            var right = second.get(10, TimeUnit.SECONDS);
            assertNotEquals(left.outcome(), right.outcome());
            assertEquals(left.ticketId(), right.ticketId());
            assertEquals(left.assigneePrincipalId(), right.assigneePrincipalId());
            created = left.outcome() == CreationOutcome.CREATED ? left : right;
        }
        assertEquals(owner.principalId(), created.assigneePrincipalId());
        var conflicting = bindTicketRevision(owner, asset.assetId(), "88888888-8888-4888-8888-888888888888");
        assertEquals("SOURCE_REVISION_CONFLICT", assertThrows(IllegalStateException.class,
                () -> service.create(reviewer, asset.assetId(), conflicting)).getMessage());

        var foreign = newAdmin();
        var ordinary = newMember(owner.tenantId(), TenantRole.TEAM_MEMBER);
        var unbound = new SourceRevision(revision.importBatchId(), revision.sourceFindingId(), "CMDB:asset-002");
        for (var actor : List.of(foreign, ordinary)) {
            assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                    () -> service.create(actor, asset.assetId(), revision)).getMessage());
        }
        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> service.create(owner, asset.assetId(), unbound)).getMessage());
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE patchit.tickets SET ticket_id = ? WHERE tenant_id = ? AND ticket_id = ?
                """, UUID.randomUUID(), owner.tenantId(), created.ticketId()));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE patchit.tickets SET assignee_principal_id = ? WHERE tenant_id = ? AND ticket_id = ?
                """, foreign.principalId(), owner.tenantId(), created.ticketId()));
        var replay = service.create(reviewer, asset.assetId(), revision);
        assertEquals(CreationOutcome.REPLAYED, replay.outcome());
        assertEquals(created.ticketId(), replay.ticketId());
        assertEquals(created.importBatchId(), replay.importBatchId());
        assertEquals(created.assigneePrincipalId(), replay.assigneePrincipalId());
        assertEquals(1, countTickets(owner.tenantId()));
        assertEquals(0, countTickets(foreign.tenantId()));
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), created.ticketId()));
    }

    @Test
    void rollsBackTicketWhenCreationAuditFailsAndPreventsRetiredCreation() throws Exception {
        var owner = newAdmin();
        var asset = identity.create(owner, "inventory:ticket-rollback", "Ticket rollback", "production");
        var revision = bindTicketRevision(owner, asset.assetId(), "22222222-2222-4222-8222-222222222222");
        var service = context.getBean(TicketCreationService.class);

        jdbc.execute("""
                ALTER TABLE patchit.audit_events ADD CONSTRAINT session11_reject_creation
                CHECK (event_type <> 'TICKET_CREATED' OR tenant_id <> '%s'::uuid) NOT VALID
                """.formatted(owner.tenantId()));
        try {
            assertThrows(DataIntegrityViolationException.class, () -> service.create(owner, asset.assetId(), revision));
        } finally {
            jdbc.execute("ALTER TABLE patchit.audit_events DROP CONSTRAINT session11_reject_creation");
        }
        assertEquals(0, countTickets(owner.tenantId()));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM patchit.audit_events WHERE tenant_id = ?",
                Integer.class, owner.tenantId()));

        context.getBean(AssetLifecycleService.class).retire(owner, asset.assetId(), "Inventory retirement");
        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> service.create(owner, asset.assetId(), revision)).getMessage());
        assertEquals(0, countTickets(owner.tenantId()));
    }

    @Test
    void assignedAssetOwnerStartsWorkAndClaimsFixWithAudit() throws Exception {
        var admin = newAdmin();
        var assignee = newMember(admin.tenantId(), TenantRole.ASSET_OWNER);
        var asset = identity.create(admin, "inventory:workflow", "Workflow asset", "production");
        jdbc.update("UPDATE patchit.assets SET owner_principal_id = ? WHERE tenant_id = ? AND asset_id = ?",
                assignee.principalId(), admin.tenantId(), asset.assetId());
        var revision = bindTicketRevision(admin, asset.assetId(), "22222222-2222-4222-8222-222222222222");
        var tickets = context.getBean(TicketCreationService.class);
        var created = tickets.create(admin, asset.assetId(), revision);
        assertEquals(assignee.principalId(), created.assigneePrincipalId());
        var workflow = context.getBean(TicketWorkflowService.class);
        assertTrue(AopUtils.isAopProxy(workflow));

        try (var client = HttpClient.newHttpClient()) {
            var cookie = login(client, assignee);
            assertTicketReadback(client, cookie, created, State.TRIAGE);
            assertEquals(new Transition(TicketWorkflowService.VERSION, created.ticketId(),
                    State.TRIAGE, State.IN_PROGRESS),
                    workflow.transition(assignee, created.ticketId(), State.TRIAGE, State.IN_PROGRESS));
            assertTicketReadback(client, cookie, created, State.IN_PROGRESS);
            assertEquals(new Transition(TicketWorkflowService.VERSION, created.ticketId(),
                    State.IN_PROGRESS, State.AWAITING_RETEST),
                    workflow.transition(assignee, created.ticketId(), State.IN_PROGRESS, State.AWAITING_RETEST));
            assertTicketReadback(client, cookie, created, State.AWAITING_RETEST);
        }
        assertEquals(List.of("TICKET_CREATED", "TICKET_STATE_CHANGED", "TICKET_STATE_CHANGED"),
                ticketEvents(admin.tenantId(), created.ticketId()));
        assertEquals(List.of("TRIAGE:IN_PROGRESS", "IN_PROGRESS:AWAITING_RETEST"), jdbc.queryForList("""
                SELECT from_state || ':' || to_state FROM patchit.audit_events
                WHERE tenant_id = ? AND ticket_id = ? AND actor_principal_id = ?
                ORDER BY occurred_at, event_id
                """, String.class, admin.tenantId(), created.ticketId(), assignee.principalId()));
        var replay = tickets.create(admin, asset.assetId(), revision);
        assertEquals(State.AWAITING_RETEST, replay.state());
        assertEquals(created.ticketId(), replay.ticketId());
        assertEquals(assignee.principalId(), replay.assigneePrincipalId());
        assertEquals(CreationOutcome.REPLAYED, replay.outcome());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void rejectsIllegalStaleForeignAndUnassignedTransitions(CapturedOutput diagnostics) throws Exception {
        var owner = newAdmin();
        var foreign = newAdmin();
        var otherAdmin = newMember(owner.tenantId(), TenantRole.ADMINISTRATOR);
        var ordinary = newMember(owner.tenantId(), TenantRole.TEAM_MEMBER);
        var asset = identity.create(owner, "inventory:workflow-denials", "Denied transitions", "production");
        var revision = bindTicketRevision(owner, asset.assetId(), "22222222-2222-4222-8222-222222222222");
        var ticket = context.getBean(TicketCreationService.class).create(owner, asset.assetId(), revision);
        var workflow = context.getBean(TicketWorkflowService.class);
        var membership = context.getBean(ActiveMembership.class);
        var disabled = new TicketWorkflowService(jdbc, membership, false);

        for (State target : List.of(State.RESOLVED, State.RISK_ACCEPTED, State.AWAITING_RETEST)) {
            assertEquals("TRANSITION_NOT_ALLOWED", assertThrows(IllegalArgumentException.class,
                    () -> workflow.transition(owner, ticket.ticketId(), State.TRIAGE, target)).getMessage());
        }
        assertEquals("TRANSITION_CONFLICT", assertThrows(IllegalStateException.class,
                () -> workflow.transition(owner, ticket.ticketId(), State.IN_PROGRESS, State.AWAITING_RETEST)).getMessage());
        for (var actor : List.of(foreign, otherAdmin, ordinary)) {
            assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                    () -> workflow.transition(actor, ticket.ticketId(), State.TRIAGE, State.IN_PROGRESS)).getMessage());
        }
        assertThrows(SecurityException.class,
                () -> disabled.transition(owner, ticket.ticketId(), State.TRIAGE, State.IN_PROGRESS));
        assertFalse(context.getBean(AuditService.class).startTicketInternal(otherAdmin, ticket.ticketId()));
        assertTrue(diagnostics.getOut().contains("Ticket transition denied: TRANSITION_NOT_ALLOWED"));
        assertTrue(diagnostics.getOut().contains("Ticket transition denied: TRANSITION_CONFLICT"));
        assertFalse(diagnostics.getOut().lines().filter(line -> line.contains("Ticket transition denied:"))
                .anyMatch(line -> line.contains(ticket.ticketId().toString()) || line.contains(owner.tenantId().toString())));

        try (var client = HttpClient.newHttpClient()) {
            var path = "/api/tickets/" + ticket.ticketId();
            var foreignCookie = login(client, foreign);
            var foreignResponse = client.send(ticketRequest(path).header("Cookie", foreignCookie).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            var absent = client.send(ticketRequest("/api/tickets/" + UUID.randomUUID())
                    .header("Cookie", foreignCookie).GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(403, foreignResponse.statusCode());
            assertEquals(absent.statusCode(), foreignResponse.statusCode());
            assertFalse(foreignResponse.body().contains(asset.assetId().toString()));
            assertFalse(foreignResponse.body().contains("TRIAGE"));
            assertTicketReadback(client, login(client, owner), ticket, State.TRIAGE);
        }
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), ticket.ticketId()));

        jdbc.update("UPDATE patchit.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                owner.tenantId(), owner.principalId());
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> workflow.transition(owner, ticket.ticketId(), State.TRIAGE, State.IN_PROGRESS))
                .getStatusCode().value());
        assertEquals("TRIAGE", jdbc.queryForObject("""
                SELECT state FROM patchit.tickets WHERE tenant_id = ? AND ticket_id = ?
                """, String.class, owner.tenantId(), ticket.ticketId()));
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), ticket.ticketId()));
    }

    @Test
    void rollsBackTransitionOnAuditFailureAndDeniesRetiredWork() throws Exception {
        var owner = newAdmin();
        var asset = identity.create(owner, "inventory:workflow-rollback", "Workflow rollback", "production");
        var revision = bindTicketRevision(owner, asset.assetId(), "22222222-2222-4222-8222-222222222222");
        var ticket = context.getBean(TicketCreationService.class).create(owner, asset.assetId(), revision);
        var workflow = context.getBean(TicketWorkflowService.class);
        jdbc.execute("""
                ALTER TABLE patchit.audit_events ADD CONSTRAINT session11_reject_transition
                CHECK (event_type <> 'TICKET_STATE_CHANGED' OR tenant_id <> '%s'::uuid) NOT VALID
                """.formatted(owner.tenantId()));
        try {
            assertThrows(DataIntegrityViolationException.class,
                    () -> workflow.transition(owner, ticket.ticketId(), State.TRIAGE, State.IN_PROGRESS));
        } finally {
            jdbc.execute("ALTER TABLE patchit.audit_events DROP CONSTRAINT session11_reject_transition");
        }
        var repository = context.getBean(TenantScopedRepository.class);
        assertEquals("TRIAGE", repository.ticket(owner, ticket.ticketId()).orElseThrow().state());
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), ticket.ticketId()));

        context.getBean(AssetLifecycleService.class).retire(owner, asset.assetId(), "Inventory retirement");
        assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                () -> workflow.transition(owner, ticket.ticketId(), State.TRIAGE, State.IN_PROGRESS)).getMessage());
        assertEquals("TRIAGE", repository.ticket(owner, ticket.ticketId()).orElseThrow().state());
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), ticket.ticketId()));
    }

    @Test
    void appendsWorkAndEvidenceMetadataInOrder() throws Exception {
        var owner = newAdmin();
        var ticket = activityTicket(owner);
        var activity = context.getBean(TicketActivityService.class);
        assertTrue(AopUtils.isAopProxy(activity));
        var first = activity.append(owner, ticket.ticketId(),
                new Command(TicketActivity.VERSION, Kind.WORK_NOTE, "Recorded the patch.", null, null));
        var second = activity.append(owner, ticket.ticketId(),
                new Command(TicketActivity.VERSION, Kind.PROPOSED_FIX, "Apply the approved update.", null, null));
        var third = activity.append(owner, ticket.ticketId(),
                new Command(TicketActivity.VERSION, Kind.ATTACHMENT_METADATA, null, "validation-summary.txt", 640L));
        assertTrue(first.sequence() < second.sequence() && second.sequence() < third.sequence());
        assertEquals(List.of(first, second, third), activity.feed(owner, ticket.ticketId(), 0));
        assertEquals(List.of(second, third), activity.feed(owner, ticket.ticketId(), first.sequence()));
        assertEquals(List.of(), activity.feed(owner, ticket.ticketId(), third.sequence()));
        assertEquals(owner.principalId(), third.actorPrincipalId());
        assertFalse(third.recordedAt().isBefore(first.recordedAt()));
        assertEquals("validation-summary.txt", third.filename());
        assertEquals(640L, third.sizeBytes());
        assertEquals(List.of(first.activityId(), second.activityId(), third.activityId()), jdbc.queryForList("""
                SELECT a.activity_id FROM patchit.ticket_activities a
                JOIN patchit.audit_events e ON (e.tenant_id, e.event_id, e.ticket_id, e.actor_principal_id)
                    = (a.tenant_id, a.activity_id, a.ticket_id, a.actor_principal_id)
                WHERE a.tenant_id = ? AND a.ticket_id = ? AND e.event_type = 'TICKET_ACTIVITY_ADDED'
                ORDER BY a.feed_sequence
                """, UUID.class, owner.tenantId(), ticket.ticketId()));
        try (var client = HttpClient.newHttpClient()) {
            assertTicketReadback(client, login(client, owner), ticket, State.TRIAGE);
        }
    }

    @Test
    void deniesInvalidOrUnauthorizedActivityWithoutPartialAudit() throws Exception {
        var owner = newAdmin();
        var other = newMember(owner.tenantId(), TenantRole.ASSET_OWNER);
        var foreign = newAdmin();
        var ticket = activityTicket(owner);
        var activity = context.getBean(TicketActivityService.class);
        var note = new Command(TicketActivity.VERSION, Kind.WORK_NOTE, "Recorded validation.", null, null);
        assertThrows(IllegalArgumentException.class, () ->
                new Command(TicketActivity.VERSION, Kind.WORK_NOTE, "<b>Markup</b>", null, null));
        assertThrows(IllegalArgumentException.class, () ->
                new Command(TicketActivity.VERSION, Kind.ATTACHMENT_METADATA, null, "reports/result.txt", 640L));
        assertThrows(IllegalArgumentException.class, () -> activity.feed(owner, ticket.ticketId(), -1));
        for (var actor : List.of(other, foreign)) {
            assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                    () -> activity.append(actor, ticket.ticketId(), note)).getMessage());
            assertEquals("Resource unavailable", assertThrows(SecurityException.class,
                    () -> activity.feed(actor, ticket.ticketId(), 0)).getMessage());
        }
        var disabled = new TicketActivityService(jdbc, context.getBean(ActiveMembership.class), false);
        assertThrows(SecurityException.class, () -> disabled.append(owner, ticket.ticketId(), note));
        jdbc.execute("""
                ALTER TABLE patchit.ticket_activities ADD CONSTRAINT session12_reject_activity
                CHECK (tenant_id <> '%s'::uuid) NOT VALID
                """.formatted(owner.tenantId()));
        try {
            assertThrows(DataIntegrityViolationException.class, () -> activity.append(owner, ticket.ticketId(), note));
        } finally {
            jdbc.execute("ALTER TABLE patchit.ticket_activities DROP CONSTRAINT session12_reject_activity");
        }
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), ticket.ticketId()));
        assertEquals(List.of(), activity.feed(owner, ticket.ticketId(), 0));
        var good = activity.append(owner, ticket.ticketId(), note);
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                DELETE FROM patchit.ticket_activities WHERE tenant_id = ? AND activity_id = ?
                """, owner.tenantId(), good.activityId()));
        context.getBean(AssetLifecycleService.class).retire(owner, ticket.assetId(), "Inventory retirement");
        assertThrows(SecurityException.class, () -> activity.append(owner, ticket.ticketId(), note));
        assertEquals(List.of(good), activity.feed(owner, ticket.ticketId(), 0));
        jdbc.update("UPDATE patchit.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                owner.tenantId(), owner.principalId());
        assertEquals(401, assertThrows(ResponseStatusException.class,
                () -> activity.feed(owner, ticket.ticketId(), 0)).getStatusCode().value());
    }

    @Test
    void grantsOneRevisionAndOneConflictForTwoConcurrentRequests() throws Exception {
        var owner = newAdmin();
        var other = newMember(owner.tenantId(), TenantRole.ADMINISTRATOR);
        var ticket = activityTicket(owner);
        var workflow = context.getBean(TicketWorkflowService.class);
        var first = transitionCommand(0, State.TRIAGE, State.IN_PROGRESS);
        var second = transitionCommand(0, State.TRIAGE, State.IN_PROGRESS);
        assertThrows(SecurityException.class, () -> workflow.transition(other, ticket.ticketId(), first));
        try (var tasks = Executors.newFixedThreadPool(2)) {
            var ready = new CountDownLatch(2);
            var start = new CountDownLatch(1);
            var left = tasks.submit(() -> transitionStatus(ready, start, workflow, owner, ticket.ticketId(), first));
            var right = tasks.submit(() -> transitionStatus(ready, start, workflow, owner, ticket.ticketId(), second));
            try {
                assertTrue(ready.await(10, TimeUnit.SECONDS));
            } finally {
                start.countDown();
            }
            assertEquals(List.of(200, 409), List.of(left.get(10, TimeUnit.SECONDS),
                    right.get(10, TimeUnit.SECONDS)).stream().sorted().toList());
        }
        assertEquals(1L, ticketRevision(owner, ticket.ticketId()));
        assertEquals(List.of(1L), jdbc.queryForList("""
                SELECT revision_after FROM patchit.audit_events
                WHERE tenant_id = ? AND ticket_id = ? AND actor_principal_id = ?
                    AND from_state = 'TRIAGE' AND to_state = 'IN_PROGRESS'
                """, Long.class, owner.tenantId(), ticket.ticketId(), owner.principalId()));
        try (var client = HttpClient.newHttpClient()) {
            assertTicketReadback(client, login(client, owner), ticket, State.IN_PROGRESS);
        }
    }

    private static int transitionStatus(CountDownLatch ready, CountDownLatch start, TicketWorkflowService workflow,
            SessionPrincipal actor, UUID ticketId, TransitionCommand command) throws InterruptedException {
        ready.countDown();
        start.await();
        try {
            var result = workflow.transition(actor, ticketId, command);
            assertEquals(command.requestId(), result.requestId());
            assertFalse(result.replayed());
            assertEquals(1L, result.revision());
            return 200;
        } catch (ResponseStatusException error) {
            assertEquals("TRANSITION_CONFLICT", error.getReason());
            return error.getStatusCode().value();
        }
    }

    private static TransitionCommand transitionCommand(long expectedRevision, State from, State to) {
        return new TransitionCommand(TicketWorkflowService.COMMAND_VERSION, UUID.randomUUID(),
                expectedRevision, from, to);
    }

    private static long ticketRevision(SessionPrincipal owner, UUID ticketId) {
        return jdbc.queryForObject("""
                SELECT revision FROM patchit.tickets WHERE tenant_id = ? AND ticket_id = ?
                """, Long.class, owner.tenantId(), ticketId);
    }

    @Test
    void returnsOriginalReceiptForDuplicateAndRejectsMismatchedReuse() throws Exception {
        var owner = newAdmin();
        var ticket = activityTicket(owner);
        var workflow = context.getBean(TicketWorkflowService.class);
        var first = transitionCommand(0, State.TRIAGE, State.IN_PROGRESS);
        try (var tasks = Executors.newFixedThreadPool(2)) {
            var ready = new CountDownLatch(2);
            var start = new CountDownLatch(1);
            var left = tasks.submit(() -> submitTransition(ready, start, workflow, owner, ticket.ticketId(), first));
            var right = tasks.submit(() -> submitTransition(ready, start, workflow, owner, ticket.ticketId(), first));
            try {
                assertTrue(ready.await(10, TimeUnit.SECONDS));
            } finally {
                start.countDown();
            }
            var leftResult = left.get(10, TimeUnit.SECONDS);
            var rightResult = right.get(10, TimeUnit.SECONDS);
            assertNotEquals(leftResult.replayed(), rightResult.replayed());
            for (var result : List.of(leftResult, rightResult)) {
                assertEquals(1L, result.revision());
                assertEquals(first.requestId(), result.requestId());
                assertEquals(ticket.ticketId(), result.ticketId());
            }
        }
        var second = transitionCommand(1, State.IN_PROGRESS, State.AWAITING_RETEST);
        assertEquals(2L, workflow.transition(owner, ticket.ticketId(), second).revision());
        assertEquals(new TransitionReceipt(ticket.ticketId(), first.requestId(), 1L,
                State.TRIAGE, State.IN_PROGRESS, true), workflow.transition(owner, ticket.ticketId(), first));
        var reused = new TransitionCommand(TicketWorkflowService.COMMAND_VERSION, first.requestId(), 1L,
                State.IN_PROGRESS, State.AWAITING_RETEST);
        var stale = transitionCommand(0, State.TRIAGE, State.IN_PROGRESS);
        for (var rejected : List.of(reused, stale)) {
            var conflict = assertThrows(ResponseStatusException.class,
                    () -> workflow.transition(owner, ticket.ticketId(), rejected));
            assertEquals(409, conflict.getStatusCode().value());
            assertEquals("TRANSITION_CONFLICT", conflict.getReason());
        }
        assertThrows(SecurityException.class, () -> workflow.transition(newAdmin(), ticket.ticketId(), first));
        assertEquals(2L, ticketRevision(owner, ticket.ticketId()));
        assertEquals(List.of(first.requestId(), second.requestId()), jdbc.queryForList("""
                SELECT request_id FROM patchit.audit_events
                WHERE tenant_id = ? AND ticket_id = ? AND request_id IS NOT NULL
                ORDER BY revision_after
                """, UUID.class, owner.tenantId(), ticket.ticketId()));
    }

    @Test
    void restoresRevisionWhenJournalFailsAndAllowsRetry() throws Exception {
        var owner = newAdmin();
        var ticket = activityTicket(owner);
        var workflow = context.getBean(TicketWorkflowService.class);
        var command = transitionCommand(0, State.TRIAGE, State.IN_PROGRESS);
        jdbc.execute("""
                ALTER TABLE patchit.audit_events ADD CONSTRAINT session12_reject_receipt
                CHECK (request_id IS DISTINCT FROM '%s'::uuid) NOT VALID
                """.formatted(command.requestId()));
        try {
            assertThrows(DataIntegrityViolationException.class, () -> workflow.transition(owner, ticket.ticketId(), command));
        } finally {
            jdbc.execute("ALTER TABLE patchit.audit_events DROP CONSTRAINT session12_reject_receipt");
        }
        assertEquals(0L, ticketRevision(owner, ticket.ticketId()));
        assertEquals("TRIAGE", context.getBean(TenantScopedRepository.class)
                .ticket(owner, ticket.ticketId()).orElseThrow().state());
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), ticket.ticketId()));
        var applied = workflow.transition(owner, ticket.ticketId(), command);
        assertFalse(applied.replayed());
        assertEquals(1L, applied.revision());
        assertTrue(workflow.transition(owner, ticket.ticketId(), command).replayed());
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE patchit.tickets SET revision = 0 WHERE tenant_id = ? AND ticket_id = ?
                """, owner.tenantId(), ticket.ticketId()));
        assertEquals(1L, ticketRevision(owner, ticket.ticketId()));
        assertEquals(List.of("TICKET_CREATED", "TICKET_STATE_CHANGED"), ticketEvents(owner.tenantId(), ticket.ticketId()));
    }

    @Test
    void preservesExactTicketSlaAndServerReceiptAcrossReplay() throws Exception {
        SessionPrincipal owner = newAdmin();
        var asset = identity.create(owner, "inventory:sla", "SLA asset", "production");
        String input = slaExport("import-sla-valid.json", owner.tenantId());
        var importer = context.getBean(TaskImportService.class);
        var imported = importer.importValidatedInternal(owner.tenantId(), "judgeit.provisional", input);
        var finding = UUID.fromString("33333333-3333-4333-8333-333333333333");
        var revision = new SourceRevision(imported.importBatchId(), finding, "CMDB:asset-001");
        context.getBean(AssetFindingService.class).associate(owner, asset.assetId(), revision);
        var creator = context.getBean(TicketCreationService.class);
        var ticket = creator.create(owner, asset.assetId(), revision);
        var reader = context.getBean(ImportedSlaService.class);
        var sla = reader.find(owner, ticket.ticketId()).orElseThrow();
        var task = new JsonMapper().readTree(input).get("tasks").get(0);
        assertEquals(Instant.parse(task.get("dueAt").asString()), sla.dueAt());
        assertEquals(Instant.parse(task.get("sourceEventAt").asString()), sla.sourceEventAt());
        assertEquals(task.get("policyVersion").asString(), sla.policyVersion());
        assertEquals(finding, sla.sourceFindingId());
        assertEquals(imported.importBatchId(), sla.importBatchId());
        assertEquals(owner.tenantId(), sla.tenantId());
        assertEquals("judgeit.provisional", sla.sourceIssuer());
        assertEquals("CMDB:asset-001", sla.assetRef());
        assertEquals(jdbc.queryForObject("""
                SELECT received_at FROM patchit.source_import_records
                WHERE tenant_id = ? AND import_batch_id = ? AND source_finding_id = ? AND asset_ref = ?
                """, java.sql.Timestamp.class, owner.tenantId(), sla.importBatchId(), finding, sla.assetRef())
                .toInstant(), sla.importedAt());
        assertEquals(ticket.ticketId(), creator.create(owner, asset.assetId(), revision).ticketId());
        assertTrue(importer.importValidatedInternal(owner.tenantId(), "judgeit.provisional", input).replayed());
        assertEquals(sla, reader.find(owner, ticket.ticketId()).orElseThrow());
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), ticket.ticketId()));
        try (HttpClient client = HttpClient.newHttpClient()) {
            assertTicketReadback(client, login(client, owner), ticket, State.TRIAGE);
        }

        var withoutDeadline = identity.create(owner, "inventory:sla-unknown", "SLA unknown", "production");
        var unknownRevision = new SourceRevision(imported.importBatchId(),
                UUID.fromString("44444444-4444-4444-8444-444444444444"), "CMDB:asset-002");
        context.getBean(AssetFindingService.class).associate(owner, withoutDeadline.assetId(), unknownRevision);
        var unknown = creator.create(owner, withoutDeadline.assetId(), unknownRevision);
        assertNull(reader.find(owner, unknown.ticketId()).orElseThrow().dueAt());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void rejectsInvalidOrRewrittenSlaWithoutMutatingSource(CapturedOutput output) throws Exception {
        var owner = newAdmin();
        var foreign = newAdmin();
        var asset = identity.create(owner, "inventory:sla-negative", "SLA asset", "production");
        var importer = context.getBean(TaskImportService.class);
        var invalid = slaExport("import-sla-invalid.json", owner.tenantId());
        assertThrows(IllegalArgumentException.class,
                () -> importer.importValidatedInternal(owner.tenantId(), "judgeit.provisional", invalid));
        String valid = slaExport("import-sla-valid.json", owner.tenantId());
        assertThrows(IllegalArgumentException.class, () -> importer.importValidatedInternal(
                owner.tenantId(), "judgeit.provisional", valid.replace("2026-12-01T00:00:00Z", "2026-12-01T00:00:00")));
        assertEquals(0, sourceSlaCount(owner, "import_batches"));
        assertEquals(0, sourceSlaCount(owner, "source_import_payloads"));
        assertEquals(0, sourceSlaCount(owner, "source_import_records"));
        assertTrue(output.getAll().contains("IMPORT_VALIDATION_REJECTED"));
        assertFalse(output.getAll().contains("CMDB:asset-001"));

        var imported = importer.importValidatedInternal(owner.tenantId(), "judgeit.provisional", valid);
        var revision = new SourceRevision(imported.importBatchId(),
                UUID.fromString("33333333-3333-4333-8333-333333333333"), "CMDB:asset-001");
        context.getBean(AssetFindingService.class).associate(owner, asset.assetId(), revision);
        var ticket = context.getBean(TicketCreationService.class).create(owner, asset.assetId(), revision);
        var reader = context.getBean(ImportedSlaService.class);
        var before = reader.find(owner, ticket.ticketId()).orElseThrow();
        assertTrue(reader.find(foreign, ticket.ticketId()).isEmpty());
        assertThrows(SecurityException.class, () -> new ImportedSlaService(jdbc,
                context.getBean(ActiveMembership.class), false).find(owner, ticket.ticketId()));
        assertThrows(IllegalStateException.class, () -> importer.importValidatedInternal(
                owner.tenantId(), "judgeit.provisional", valid.replace("2026-12-01T00:00:00Z", "2026-12-03T00:00:00Z")));
        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update("""
                UPDATE patchit.source_import_records SET due_at = CURRENT_TIMESTAMP
                WHERE tenant_id = ? AND import_batch_id = ?
                """, owner.tenantId(), imported.importBatchId()));
        try (HttpClient client = HttpClient.newHttpClient()) {
            var cookie = login(client, owner);
            var csrf = client.send(ticketRequest("/api/auth/csrf").header("Cookie", cookie).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, csrf.statusCode());
            var token = new JsonMapper().readTree(csrf.body());
            var denied = client.send(ticketRequest("/api/tickets/" + ticket.ticketId())
                    .header("Cookie", cookie)
                    .header(token.get("headerName").asString(), token.get("token").asString())
                    .header("Content-Type", "application/json")
                    .method("PATCH", HttpRequest.BodyPublishers.ofString("{\"dueAt\":\"2026-12-03T00:00:00Z\"}"))
                    .build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(403, denied.statusCode());
            assertFalse(denied.body().contains("CMDB:asset-001"));
        }
        assertEquals(before, reader.find(owner, ticket.ticketId()).orElseThrow());
        assertEquals(1, sourceSlaCount(owner, "source_import_payloads"));
        assertEquals(2, sourceSlaCount(owner, "source_import_records"));
        assertEquals(List.of("TICKET_CREATED"), ticketEvents(owner.tenantId(), ticket.ticketId()));
    }

    private static int sourceSlaCount(SessionPrincipal owner, String table) {
        return jdbc.queryForObject("SELECT count(*) FROM patchit." + table + " WHERE tenant_id = ?",
                Integer.class, owner.tenantId());
    }

    private static String slaExport(String fixture, UUID tenantId) throws Exception {
        return Files.readString(Path.of("../contracts/fixtures/session-13", fixture))
                .replace("11111111-1111-4111-8111-111111111111", tenantId.toString());
    }

    private static TransitionReceipt submitTransition(CountDownLatch ready, CountDownLatch start,
            TicketWorkflowService workflow, SessionPrincipal actor, UUID ticketId, TransitionCommand command)
            throws InterruptedException {
        ready.countDown();
        start.await();
        return workflow.transition(actor, ticketId, command);
    }

    @Test
    void assignedOperatorStartsWorkAndReadsPersistedBoardAndAudit() throws Exception {
        var owner = newAdmin();
        var work = activityTicket(owner);
        int originalAudit = countTicketAudit(owner, work);
        try (var client = HttpClient.newBuilder().localAddress(InetAddress.getByName("127.0.0.21")).build()) {
            String cookie = login(client, owner);
            var before = boardTicket(client, cookie, work);
            assertEquals("TRIAGE", before.get("state").asString());
            assertEquals(0, before.get("revision").asLong());
            assertTrue(before.get("canStart").asBoolean());

            UUID request = UUID.randomUUID();
            assertEquals(204, startWork(client, cookie, work, request, "0", true).statusCode());
            assertEquals(204, startWork(client, cookie, work, request, "0", true).statusCode());
            var after = boardTicket(client, cookie, work);
            assertEquals("IN_PROGRESS", after.get("state").asString());
            assertEquals(1, after.get("revision").asLong());
            assertFalse(after.get("canStart").asBoolean());

            assertEquals(1, ticketRevision(owner, work.ticketId()));
            assertEquals(originalAudit + 1, countTicketAudit(owner, work));
            assertEquals("TRIAGE:IN_PROGRESS:1", jdbc.queryForObject("""
                    SELECT from_state || ':' || to_state || ':' || revision_after FROM patchit.audit_events
                    WHERE tenant_id = ? AND ticket_id = ? AND request_id = ?
                    """, String.class, owner.tenantId(), work.ticketId(), request));
        }
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_CHROMIUM", matches = ".+")
    void keyboardOperatorSeesPersistedColumnAfterBrowserReload() throws Exception {
        var owner = newAdmin();
        var work = activityTicket(owner);
        int before = countTicketAudit(owner, work);
        runTicketBrowser(owner, work, "board");
        assertEquals(1, ticketRevision(owner, work.ticketId()));
        assertEquals(before + 1, countTicketAudit(owner, work));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void boardRejectsWrongActorNoCsrfAndStaleRevision(CapturedOutput output) throws Exception {
        var owner = newAdmin();
        var operator = newMember(owner.tenantId(), TenantRole.ADMINISTRATOR);
        var outsider = newAdmin();
        var work = activityTicket(owner);
        int audit = countTicketAudit(owner, work);
        try (var client = HttpClient.newBuilder().localAddress(InetAddress.getByName("127.0.0.22")).build()) {
            String ownerCookie = login(client, owner);
            String operatorCookie = login(client, operator);
            String outsiderCookie = login(client, outsider);
            assertFalse(boardTicket(client, operatorCookie, work).get("canStart").asBoolean());
            var outsideBoard = client.send(ticketRequest("/api/tickets/board").header("Cookie", outsiderCookie)
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            assertEquals(200, outsideBoard.statusCode());
            assertEquals(0, new JsonMapper().readTree(outsideBoard.body()).get("tickets").size());

            assertEquals(404, startWork(client, operatorCookie, work, UUID.randomUUID(), "0", true).statusCode());
            assertEquals(404, startWork(client, outsiderCookie, work, UUID.randomUUID(), "0", true).statusCode());
            assertEquals(403, startWork(client, ownerCookie, work, UUID.randomUUID(), "0", false).statusCode());
            assertEquals(400, startWork(client, ownerCookie, work, UUID.randomUUID(), "1.5", true).statusCode());
            assertEquals(409, startWork(client, ownerCookie, work, UUID.randomUUID(), "1", true).statusCode());
            assertEquals("TRIAGE", boardTicket(client, ownerCookie, work).get("state").asString());
        }
        assertEquals(0, ticketRevision(owner, work.ticketId()));
        assertEquals(audit, countTicketAudit(owner, work));
        var conflicts = output.getAll().lines().filter(line -> line.contains("TRANSITION_CONFLICT")).toList();
        assertFalse(conflicts.isEmpty());
        assertTrue(conflicts.stream().noneMatch(line -> line.contains(work.ticketId().toString())));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_CHROMIUM", matches = ".+")
    void browserRestoresConfirmedColumnWhenStartNetworkFails() throws Exception {
        var owner = newAdmin();
        var work = activityTicket(owner);
        int before = countTicketAudit(owner, work);
        runTicketBrowser(owner, work, "board-network");
        assertEquals(0, ticketRevision(owner, work.ticketId()));
        assertEquals(before, countTicketAudit(owner, work));
    }

    @Test
    void detailShowsExactFindingAndIndependentTimelineAcrossPagesWithoutWriting() throws Exception {
        var owner = newAdmin();
        var work = verifiedDetailTicket(owner);
        int audit = countTicketAudit(owner, work);
        try (var client = HttpClient.newBuilder().localAddress(InetAddress.getByName("127.0.0.23")).build()) {
            String cookie = login(client, owner);
            assertTrue(boardTicket(client, cookie, work).get("canViewDetails").asBoolean());
            var detail = detailPage(client, cookie, work, "");
            var ticket = detail.get("ticket");
            assertEquals(work.ticketId().toString(), ticket.get("ticketId").asString());
            assertEquals(work.assetId().toString(), ticket.get("assetId").asString());
            assertEquals("Work log asset", ticket.get("assetLabel").asString());
            assertEquals("judgeit.provisional", ticket.get("sourceIssuer").asString());
            assertEquals(work.sourceFindingId().toString(), ticket.get("sourceFindingId").asString());
            assertEquals("22222222-2222-4222-8222-222222222222", ticket.get("sourceExportId").asString());
            assertEquals("CRITICAL", ticket.get("severity").asString());
            assertEquals("2026-12-01T00:00:00Z", ticket.get("sourceDueAt").asString());
            assertEquals("RESOLVED", ticket.get("state").asString());
            assertEquals(3, ticket.get("revision").asLong());
            var kinds = new ArrayList<String>();
            for (var event : detail.get("events")) {
                kinds.add(event.get("kind").asString());
            }
            assertEquals(List.of("INDEPENDENT_VERIFICATION", "RETEST_REQUESTED", "PROPOSED_FIX",
                    "TICKET_STATE_CHANGED", "TICKET_CREATED"), kinds);
            assertEquals("PASSED", detail.get("events").get(0).get("verificationOutcome").asString());
            assertTrue(detail.get("nextBefore").isNull());
            assertFalse(detail.toString().contains("ev_fix_detail"));
            assertFalse(detail.toString().contains("ev_verify_detail"));
            assertEquals(audit, countTicketAudit(owner, work));

            jdbc.update("""
                    INSERT INTO patchit.audit_events
                        (tenant_id, event_id, actor_principal_id, ticket_id, event_type, occurred_at)
                    SELECT ?, gen_random_uuid(), ?, ?, 'TICKET_ACTIVITY_ADDED', clock_timestamp()
                    FROM generate_series(1, 100)
                    """, owner.tenantId(), owner.principalId(), work.ticketId());
            var first = detailPage(client, cookie, work, "");
            assertEquals(100, first.get("events").size());
            String cursor = first.get("nextBefore").asString();
            assertEquals(cursor, first.get("events").get(99).get("eventId").asString());
            var older = detailPage(client, cookie, work, "?before=" + cursor);
            assertTrue(older.get("nextBefore").isNull());
            assertEquals(audit, older.get("events").size());
            var ids = new HashSet<String>();
            for (var event : first.get("events")) assertTrue(ids.add(event.get("eventId").asString()));
            for (var event : older.get("events")) assertTrue(ids.add(event.get("eventId").asString()));
            assertEquals(audit + 100, countTicketAudit(owner, work));
        }
        assertEquals(3, ticketRevision(owner, work.ticketId()));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_CHROMIUM", matches = ".+")
    void browserShowsProvenanceAndIndependentRetestWithoutChangingEvidence() throws Exception {
        var owner = newAdmin();
        var work = verifiedDetailTicket(owner);
        int before = countTicketAudit(owner, work);
        runTicketBrowser(owner, work, "detail");
        assertEquals(3, ticketRevision(owner, work.ticketId()));
        assertEquals(before, countTicketAudit(owner, work));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void detailRejectsExpiredMembershipAndForeignTicketOrCursorWithoutLeaking(CapturedOutput output)
            throws Exception {
        var owner = newAdmin();
        var unassigned = newMember(owner.tenantId(), TenantRole.ADMINISTRATOR);
        var outsider = newAdmin();
        var work = activityTicket(owner);
        var foreign = activityTicket(outsider);
        addRestrictedDetailFixture(owner, work);
        int audit = countTicketAudit(owner, work);
        try (var client = HttpClient.newBuilder().localAddress(InetAddress.getByName("127.0.0.24")).build()) {
            String ownerCookie = login(client, owner);
            String unassignedCookie = login(client, unassigned);
            String outsiderCookie = login(client, outsider);
            assertFalse(boardTicket(client, unassignedCookie, work).get("canViewDetails").asBoolean());
            var detail = detailPage(client, ownerCookie, work, "");
            assertEquals("missing-report.txt", detail.get("events").get(0).get("attachmentName").asString());
            assertEquals(128, detail.get("events").get(0).get("attachmentSizeBytes").asLong());
            assertEquals("**unfinished [report](", detail.get("events").get(1).get("noteText").asString());
            assertFalse(detail.toString().contains("evidenceRef"));
            String foreignCursor = detailPage(client, outsiderCookie, foreign, "")
                    .get("events").get(0).get("eventId").asString();
            for (var denied : List.of(detailResponse(client, unassignedCookie, work, ""),
                    detailResponse(client, outsiderCookie, work, ""),
                    detailResponse(client, ownerCookie, work, "?before=" + foreignCursor))) {
                assertEquals(404, denied.statusCode());
                assertEquals("", denied.body());
            }
            assertEquals(400, detailResponse(client, ownerCookie, work, "?before=invalid").statusCode());
            jdbc.update("UPDATE patchit.memberships SET role = 'TEAM_MEMBER' WHERE tenant_id = ? AND principal_id = ?",
                    owner.tenantId(), owner.principalId());
            var expired = detailResponse(client, ownerCookie, work, "");
            assertEquals(401, expired.statusCode());
            assertEquals("", expired.body());
            assertEquals("no-store", expired.headers().firstValue("Cache-Control").orElseThrow());
        }
        assertEquals(0, ticketRevision(owner, work.ticketId()));
        assertEquals(audit, countTicketAudit(owner, work));
        var denials = output.getAll().lines().filter(line -> line.contains("Ticket detail denied:")).toList();
        assertTrue(denials.stream().anyMatch(line -> line.endsWith("status 401")));
        assertTrue(denials.stream().anyMatch(line -> line.endsWith("status 404")));
        assertTrue(denials.stream().noneMatch(line -> line.contains(work.ticketId().toString())
                || line.contains(owner.tenantId().toString()) || line.contains("missing-report.txt")));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_CHROMIUM", matches = ".+")
    void browserShowsMissingAttachmentAndMalformedMarkdownAsInertText() throws Exception {
        var owner = newAdmin();
        var work = activityTicket(owner);
        addRestrictedDetailFixture(owner, work);
        int before = countTicketAudit(owner, work);
        runTicketBrowser(owner, work, "detail-safety");
        assertEquals(0, ticketRevision(owner, work.ticketId()));
        assertEquals(before, countTicketAudit(owner, work));
    }

    private static void addRestrictedDetailFixture(SessionPrincipal owner, Ticket work) {
        var activity = context.getBean(TicketActivityService.class);
        activity.append(owner, work.ticketId(),
                new Command(TicketActivity.VERSION, Kind.WORK_NOTE, "**unfinished [report](", null, null));
        activity.append(owner, work.ticketId(),
                new Command(TicketActivity.VERSION, Kind.ATTACHMENT_METADATA, null, "missing-report.txt", 128L));
    }

    private static Ticket verifiedDetailTicket(SessionPrincipal owner) throws Exception {
        var work = activityTicket(owner);
        var verifier = newMember(owner.tenantId(), TenantRole.VERIFIER);
        context.getBean(TicketWorkflowService.class).transition(owner, work.ticketId(), State.TRIAGE, State.IN_PROGRESS);
        context.getBean(TicketActivityService.class).append(owner, work.ticketId(),
                new Command(TicketActivity.VERSION, Kind.PROPOSED_FIX, "Synthetic fix summary", null, null));
        var retest = new RetestService(jdbc, context.getBean(ActiveMembership.class),
                context.getBean(TransactionTemplate.class));
        var request = retest.submit(owner, work.ticketId(), new RetestRequest.Command(RetestRequest.VERSION,
                UUID.randomUUID(), 1L, verifier.principalId(), "ev_fix_detail")).request();
        retest.recordVerification(verifier, work.ticketId(), new Verification.Command(Verification.VERSION,
                UUID.randomUUID(), request.requestId(), request.revision(), Verification.Method.MANUAL_REVIEW,
                request.submittedAt(), Verification.Outcome.PASSED, "ev_verify_detail", Verification.POLICY_VERSION));
        return work;
    }

    private static HttpResponse<String> detailResponse(HttpClient client, String cookie, Ticket ticket, String query)
            throws Exception {
        return client.send(ticketRequest("/api/tickets/" + ticket.ticketId() + "/detail" + query)
                .header("Cookie", cookie).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode detailPage(HttpClient client, String cookie, Ticket ticket, String query)
            throws Exception {
        var response = detailResponse(client, cookie, ticket, query);
        assertEquals(200, response.statusCode());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
        var detail = new JsonMapper().readTree(response.body());
        assertEquals("patchit-ticket-detail/0", detail.get("contractVersion").asString());
        return detail;
    }

    @Test
    void inventoryFiltersByAssetTeamAndStateAndShowsPersistedOwnership() throws Exception {
        var owner = newAdmin();
        var work = activityTicket(owner);
        var team = newTeam(owner.tenantId());
        var otherTeam = newTeam(owner.tenantId());
        assets.transferOwnership(owner, work.assetId(), team, Classification.INTERNAL, Status.ACTIVE);
        identity.addAlias(owner, work.assetId(), "proxy-edge");
        var other = identity.create(owner, "inventory:other", "Proxy spare", "production");
        assets.transferOwnership(owner, other.assetId(), otherTeam, Classification.INTERNAL, Status.ACTIVE);
        int before = countTicketAudit(owner, work);
        try (var client = HttpClient.newBuilder().localAddress(InetAddress.getByName("127.0.0.41")).build()) {
            var cookie = login(client, owner);
            var list = previewJson(client, cookie, "/api/assets/inventory?q=proxy&team=" + team + "&state=TRIAGE");
            assertEquals("patchit-asset-inventory/0", list.get("contractVersion").asString());
            assertEquals(1, list.get("total").asLong());
            assertEquals(1, list.get("assets").size());
            var row = list.get("assets").get(0);
            assertEquals(work.assetId().toString(), row.get("assetId").asString());
            assertEquals(team.toString(), row.get("ownerTeamId").asString());
            assertEquals("ACTIVE", row.get("status").asString());
            assertTrue(list.get("nextCursor").isNull());
            var detail = previewJson(client, cookie, "/api/assets/" + work.assetId() + "/inventory-detail");
            assertEquals("patchit-asset-detail/0", detail.get("contractVersion").asString());
            assertEquals("inventory:ticket-worklog", detail.get("externalKey").asString());
            assertEquals("proxy-edge", detail.get("aliases").get(0).asString());
            assertEquals(work.sourceFindingId().toString(), detail.get("findings").get(0).get("sourceFindingId").asString());
            var history = detail.get("history");
            assertEquals(3, history.size());
            assertTrue(history.toString().contains("OWNERSHIP_CHANGED"));
        }
        assertEquals(0, ticketRevision(owner, work.ticketId()));
        assertEquals(before, countTicketAudit(owner, work));
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void inventoryKeepsSharedAliasesLocalAndDeniesForeignOrRevokedReads(CapturedOutput output) throws Exception {
        var admin = newAdmin();
        var other = newAdmin();
        var ordinary = newMember(admin.tenantId(), TenantRole.TEAM_MEMBER);
        var local = identity.create(admin, "inventory:local", "Local asset", "production");
        var spare = identity.create(admin, "inventory:spare", "Local spare", "production");
        var foreign = identity.create(other, "inventory:foreign", "Foreign asset", "production");
        identity.addAlias(admin, local.assetId(), "shared-edge");
        identity.addAlias(admin, spare.assetId(), "shared-spare");
        identity.addAlias(other, foreign.assetId(), "shared-edge");
        int before = jdbc.queryForObject("SELECT count(*) FROM patchit.asset_identity_events WHERE tenant_id = ?",
                Integer.class, admin.tenantId());
        try (var client = HttpClient.newBuilder().localAddress(InetAddress.getByName("127.0.0.42")).build()) {
            String cookie = login(client, admin);
            var list = previewJson(client, cookie, "/api/assets/inventory?q=shared");
            assertEquals(2, list.get("total").asLong());
            assertTrue(list.toString().contains(local.assetId().toString()));
            assertTrue(list.toString().contains(spare.assetId().toString()));
            assertFalse(list.toString().contains(foreign.assetId().toString()));
            var empty = previewJson(client, cookie, "/api/assets/inventory?q=%25");
            assertEquals(0, empty.get("total").asLong());
            assertEquals(0, empty.get("assets").size());
            for (UUID id : List.of(foreign.assetId(), UUID.randomUUID())) {
                var denied = previewResponse(client, cookie, "/api/assets/" + id + "/inventory-detail");
                assertEquals(404, denied.statusCode());
                assertEquals("", denied.body());
                assertEquals("no-store", denied.headers().firstValue("Cache-Control").orElseThrow());
            }
            assertEquals(404, previewResponse(client, login(client, ordinary), "/api/assets/inventory").statusCode());
            jdbc.update("UPDATE patchit.memberships SET active = false WHERE tenant_id = ? AND principal_id = ?",
                    admin.tenantId(), admin.principalId());
            assertEquals(401, previewResponse(client, cookie, "/api/assets/inventory").statusCode());
        }
        assertEquals(before, jdbc.queryForObject("SELECT count(*) FROM patchit.asset_identity_events WHERE tenant_id = ?",
                Integer.class, admin.tenantId()));
        assertTrue(output.getOut().contains("Asset preview unavailable: status 404"));
        assertFalse(output.getOut().contains(foreign.assetId().toString()));
    }

    @Test
    void ticketSearchSortsAndCountsAcrossLargeTenantCollection() throws Exception {
        var owner = newAdmin();
        var collection = inventoryCollection(owner, 125);
        var other = newAdmin();
        inventoryCollection(other, 1);
        int originalAudit = countTicketAudit(owner, collection.ticket());
        var seen = new java.util.ArrayList<String>();
        try (var client = HttpClient.newBuilder().localAddress(InetAddress.getByName("127.0.0.43")).build()) {
            var cookie = login(client, owner);
            String path = "/api/tickets/board/search?q=bulk-proxy&state=TRIAGE&team=" + collection.team()
                    + "&order=DESC";
            String next = "";
            for (int page = 0; page < 6; page++) {
                var result = previewJson(client, cookie, path + next);
                assertEquals("patchit-ticket-search/0", result.get("contractVersion").asString());
                assertEquals(126, result.get("total").asLong());
                assertEquals(page == 5 ? 1 : 25, result.get("tickets").size());
                result.get("tickets").forEach(card -> {
                    assertEquals("TRIAGE", card.get("state").asString());
                    assertEquals(collection.ticket().assetId().toString(), card.get("assetId").asString());
                    seen.add(card.get("ticketId").asString());
                });
                if (page == 5) assertTrue(result.get("nextCursor").isNull());
                else next = "&cursor=" + result.get("nextCursor").asString();
            }
            assertEquals(seen.stream().sorted(java.util.Comparator.reverseOrder()).distinct().toList(), seen);
            var exact = previewJson(client, cookie, "/api/tickets/board/search?q=" + collection.ticket().ticketId());
            assertEquals(1, exact.get("total").asLong());
            assertTrue(exact.get("tickets").get(0).get("canStart").asBoolean());
        }
        assertEquals(originalAudit, countTicketAudit(owner, collection.ticket()));
        assertEquals(0, ticketRevision(owner, collection.ticket().ticketId()));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_CHROMIUM", matches = ".+")
    void inventoryAndTicketFiltersWorkOnSmallViewportWithKeyboard() throws Exception {
        var owner = newAdmin();
        var collection = inventoryCollection(owner, 50);
        runInventoryBrowser(owner, collection, "filters");
        assertEquals(0, ticketRevision(owner, collection.ticket().ticketId()));
    }

    private record InventoryCollection(Ticket ticket, UUID team) {
    }

    private static InventoryCollection inventoryCollection(SessionPrincipal owner, int additional) throws Exception {
        var work = activityTicket(owner);
        var team = newTeam(owner.tenantId());
        assets.transferOwnership(owner, work.assetId(), team, Classification.INTERNAL, Status.ACTIVE);
        identity.addAlias(owner, work.assetId(), "bulk-proxy");
        jdbc.update("""
                INSERT INTO patchit.tickets
                    (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer, source_finding_id, state)
                SELECT ?, ('10000000-0000-4000-8000-' || lpad(n::text, 12, '0'))::uuid, ?, ?,
                    'judgeit.provisional', ('20000000-0000-4000-8000-' || lpad(n::text, 12, '0'))::uuid, 'TRIAGE'
                FROM generate_series(1, ?) n
                """, owner.tenantId(), work.assetId(), work.importBatchId(), additional);
        return new InventoryCollection(work, team);
    }

    private static void runInventoryBrowser(SessionPrincipal owner, InventoryCollection collection, String scenario)
            throws Exception {
        String password = UUID.randomUUID().toString();
        jdbc.update("UPDATE patchit.principals SET password_hash = ? WHERE principal_id = ?",
                context.getBean(PasswordEncoder.class).encode(password), owner.principalId());
        int port = ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        Path log = Files.createTempFile("patchit-session18-browser-", ".log");
        try {
            var process = new ProcessBuilder("node", "../frontend/tests/browser/session18.mjs", String.valueOf(port),
                    owner.tenantId() + "/" + owner.principalId(), password, collection.team().toString(), scenario)
                    .redirectErrorStream(true).redirectOutput(log.toFile()).start();
            try {
                assertTrue(process.waitFor(45, TimeUnit.SECONDS), "Browser fixture exceeded 45 seconds");
                String output = Files.readString(log);
                assertEquals(0, process.exitValue(), output);
                assertTrue(output.contains("Chromium inventory check passed"), output);
            } finally {
                process.destroyForcibly();
            }
        } finally {
            Files.deleteIfExists(log);
        }
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void ticketSearchRejectsMalformedAndStaleCursorsWithoutReadSideEffects(CapturedOutput output) throws Exception {
        var owner = newAdmin();
        var foreign = newAdmin();
        var ordinary = newMember(owner.tenantId(), TenantRole.TEAM_MEMBER);
        var collection = inventoryCollection(owner, 27);
        inventoryCollection(foreign, 27);
        int before = countTicketAudit(owner, collection.ticket());
        String path = "/api/tickets/board/search?q=bulk-proxy&state=TRIAGE&order=ASC";
        try (var client = HttpClient.newBuilder().localAddress(InetAddress.getByName("127.0.0.44")).build()) {
            String local = login(client, owner);
            var page = previewJson(client, local, path);
            String cursor = page.get("nextCursor").asString();
            var malformed = previewResponse(client, local, path + "&cursor=invalid");
            assertEquals(400, malformed.statusCode());
            assertEquals("", malformed.body());
            var stale = previewResponse(client, local, path.replace("ASC", "DESC") + "&cursor=" + cursor);
            assertEquals(409, stale.statusCode());
            assertEquals("", stale.body());
            assertEquals("no-store", stale.headers().firstValue("Cache-Control").orElseThrow());
            var foreignResponse = previewResponse(client, login(client, foreign), path + "&cursor=" + cursor);
            assertEquals(409, foreignResponse.statusCode());
            assertEquals("", foreignResponse.body());
            assertEquals(404, previewResponse(client, login(client, ordinary), path).statusCode());
            assertEquals(28, previewJson(client, local, path).get("total").asLong());
            String generated = path.replace("bulk-proxy", "10000000-0000-4000-8000-");
            var generatedPage = previewJson(client, local, generated);
            assertEquals(27, generatedPage.get("total").asLong());
            String generatedCursor = generatedPage.get("nextCursor").asString();
            assertEquals(1, jdbc.update("""
                    DELETE FROM patchit.tickets WHERE tenant_id = ? AND ticket_id = ? AND binding_asset_ref IS NULL
                    """, owner.tenantId(), UUID.fromString(generatedCursor.substring(0, 36))));
            var gone = previewResponse(client, local, generated + "&cursor=" + generatedCursor);
            assertEquals(409, gone.statusCode());
            assertEquals("", gone.body());
            assertEquals(27, previewJson(client, local, path).get("total").asLong());
        }
        assertEquals(before, countTicketAudit(owner, collection.ticket()));
        assertEquals(0, ticketRevision(owner, collection.ticket().ticketId()));
        assertTrue(output.getOut().contains("Ticket search rejected a stale cursor"));
        assertFalse(output.getOut().contains(collection.ticket().ticketId().toString()));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "PATCHIT_TEST_CHROMIUM", matches = ".+")
    void ticketSearchAnnouncesStalePageAndKeepsKeyboardExit() throws Exception {
        var owner = newAdmin();
        var collection = inventoryCollection(owner, 26);
        runInventoryBrowser(owner, collection, "stale");
        assertEquals(0, ticketRevision(owner, collection.ticket().ticketId()));
    }

    private static HttpResponse<String> previewResponse(HttpClient client, String cookie, String path) throws Exception {
        return client.send(ticketRequest(path).header("Cookie", cookie).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private static JsonNode previewJson(HttpClient client, String cookie, String path) throws Exception {
        var response = previewResponse(client, cookie, path);
        assertEquals(200, response.statusCode(), response.body());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
        return new JsonMapper().readTree(response.body());
    }

    private static void runTicketBrowser(SessionPrincipal owner, Ticket work, String scenario) throws Exception {
        String password = UUID.randomUUID().toString();
        jdbc.update("UPDATE patchit.principals SET password_hash = ? WHERE principal_id = ?",
                context.getBean(PasswordEncoder.class).encode(password), owner.principalId());
        int port = ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        Path browserLog = Files.createTempFile("patchit-session17-browser-", ".log");
        try {
            var process = new ProcessBuilder("node", "../frontend/tests/browser/session17.mjs", String.valueOf(port),
                    owner.tenantId() + "/" + owner.principalId(), password, work.ticketId().toString(), scenario)
                    .redirectErrorStream(true).redirectOutput(browserLog.toFile()).start();
            try {
                assertTrue(process.waitFor(40, TimeUnit.SECONDS), "Browser fixture exceeded 40 seconds");
                String browserOutput = Files.readString(browserLog);
                assertEquals(0, process.exitValue(), browserOutput);
                assertTrue(browserOutput.contains("Chromium browser check passed"), browserOutput);
            } finally {
                process.destroyForcibly();
            }
        } finally {
            Files.deleteIfExists(browserLog);
        }
    }

    private static int countTicketAudit(SessionPrincipal actor, Ticket ticket) {
        return jdbc.queryForObject("SELECT count(*) FROM patchit.audit_events WHERE tenant_id = ? AND ticket_id = ?",
                Integer.class, actor.tenantId(), ticket.ticketId());
    }

    private static JsonNode boardTicket(HttpClient client, String cookie, Ticket ticket)
            throws Exception {
        var response = client.send(ticketRequest("/api/tickets/board").header("Cookie", cookie).GET().build(),
                HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
        var board = new JsonMapper().readTree(response.body());
        assertEquals("patchit-ticket-board/0", board.get("contractVersion").asString());
        assertFalse(board.get("truncated").asBoolean());
        assertEquals(1, board.get("tickets").size());
        var card = board.get("tickets").get(0);
        assertEquals(ticket.ticketId().toString(), card.get("ticketId").asString());
        assertEquals(ticket.assetId().toString(), card.get("assetId").asString());
        return card;
    }

    private static HttpResponse<String> startWork(HttpClient client, String cookie, Ticket ticket,
            UUID requestId, String revision, boolean includeCsrf) throws Exception {
        var request = ticketRequest("/api/tickets/" + ticket.ticketId() + "/start")
                .header("Cookie", cookie).header("Content-Type", "application/x-www-form-urlencoded");
        if (includeCsrf) {
            var response = client.send(ticketRequest("/api/auth/csrf").header("Cookie", cookie).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, response.statusCode());
            var token = new JsonMapper().readTree(response.body());
            request.header(token.get("headerName").asString(), token.get("token").asString());
        }
        return client.send(request.POST(HttpRequest.BodyPublishers.ofString(
                "contractVersion=patchit-ticket-start%2F0&requestId=" + requestId + "&expectedRevision=" + revision))
                .build(), HttpResponse.BodyHandlers.ofString());
    }

    private static Ticket activityTicket(SessionPrincipal owner) throws Exception {
        var asset = identity.create(owner, "inventory:ticket-worklog", "Work log asset", "production");
        var revision = bindTicketRevision(owner, asset.assetId(), "22222222-2222-4222-8222-222222222222");
        return context.getBean(TicketCreationService.class).create(owner, asset.assetId(), revision);
    }

    private static String login(HttpClient client, SessionPrincipal actor) throws Exception {
        String password = UUID.randomUUID().toString();
        jdbc.update("UPDATE patchit.principals SET password_hash = ? WHERE principal_id = ?",
                context.getBean(PasswordEncoder.class).encode(password), actor.principalId());
        var csrf = client.send(ticketRequest("/api/auth/csrf").GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, csrf.statusCode());
        var token = new JsonMapper().readTree(csrf.body());
        var authenticated = client.send(ticketRequest("/api/auth/login")
                .header("Cookie", sessionCookie(csrf))
                .header(token.get("headerName").asString(), token.get("token").asString())
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString("username=" + actor.tenantId() + "%2F"
                        + actor.principalId() + "&password=" + password))
                .build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(204, authenticated.statusCode());
        return sessionCookie(authenticated);
    }

    private static HttpRequest.Builder ticketRequest(String path) {
        int port = ((ServletWebServerApplicationContext) context).getWebServer().getPort();
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
                .timeout(Duration.ofSeconds(5));
    }

    private static String sessionCookie(HttpResponse<String> response) {
        return response.headers().allValues("Set-Cookie").stream()
                .filter(value -> value.startsWith("JSESSIONID=")).findFirst().orElseThrow().split(";", 2)[0];
    }

    private static void assertTicketReadback(HttpClient client, String cookie, Ticket ticket, State state)
            throws Exception {
        var response = client.send(ticketRequest("/api/tickets/" + ticket.ticketId())
                .header("Cookie", cookie).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode());
        assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
        var projection = new JsonMapper().readTree(response.body());
        assertEquals(3, projection.size());
        assertEquals(ticket.ticketId().toString(), projection.get("ticketId").asString());
        assertEquals(ticket.assetId().toString(), projection.get("assetId").asString());
        assertEquals(state.name(), projection.get("state").asString());
    }

    private static SourceRevision bindTicketRevision(SessionPrincipal admin, UUID assetId, String exportId)
            throws Exception {
        var raw = twoAssetExport(admin.tenantId()).replace("22222222-2222-4222-8222-222222222222", exportId);
        var imported = context.getBean(TaskImportService.class)
                .importValidatedInternal(admin.tenantId(), "judgeit.provisional", raw);
        var revision = new SourceRevision(imported.importBatchId(),
                UUID.fromString("33333333-3333-4333-8333-333333333333"), "CMDB:asset-001");
        context.getBean(AssetFindingService.class).associate(admin, assetId, revision);
        return revision;
    }

    private static int countTickets(UUID tenantId) {
        return jdbc.queryForObject("SELECT count(*) FROM patchit.tickets WHERE tenant_id = ?",
                Integer.class, tenantId);
    }

    private static List<String> ticketEvents(UUID tenantId, UUID ticketId) {
        return jdbc.queryForList("""
                SELECT event_type FROM patchit.audit_events WHERE tenant_id = ? AND ticket_id = ?
                ORDER BY occurred_at, event_id
                """, String.class, tenantId, ticketId);
    }

    private static UUID ticket(SessionPrincipal actor, UUID assetId, UUID batch, UUID finding, String state) {
        UUID ticket = UUID.randomUUID();
        jdbc.update("""
                INSERT INTO patchit.tickets
                    (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer, source_finding_id, state)
                VALUES (?, ?, ?, ?, 'judgeit.provisional', ?, ?)
                """, actor.tenantId(), ticket, assetId, batch, finding, state);
        return ticket;
    }

    private static String twoAssetExport(UUID tenantId) throws Exception {
        return Files.readString(Path.of("../contracts/fixtures/session-10/two-asset-remediation.json"))
                .replace("11111111-1111-4111-8111-111111111111", tenantId.toString());
    }

    private static int countLinks(UUID tenantId) {
        return jdbc.queryForObject("SELECT count(*) FROM patchit.asset_finding_links WHERE tenant_id = ?",
                Integer.class, tenantId);
    }

    private static int claimAlias(CountDownLatch start, SessionPrincipal actor, UUID assetId)
            throws InterruptedException {
        start.await();
        try {
            identity.addAlias(actor, assetId, "same-alias");
            return 1;
        } catch (IllegalArgumentException conflict) {
            assertEquals("Asset alias is unavailable", conflict.getMessage());
            return 0;
        }
    }

    private static SessionPrincipal newAdmin() {
        UUID tenant = UUID.randomUUID();
        jdbc.update("INSERT INTO patchit.tenants (tenant_id, tenant_key) VALUES (?, ?)", tenant, tenant.toString());
        return newMember(tenant, TenantRole.ADMINISTRATOR);
    }

    private static SessionPrincipal newMember(UUID tenant, TenantRole role) {
        UUID principal = UUID.randomUUID();
        String login = principal.toString();
        String hash = "$2a$12$" + "x".repeat(53);
        jdbc.update("INSERT INTO patchit.principals (principal_id, login_name, password_hash) VALUES (?, ?, ?)",
                principal, login, hash);
        jdbc.update("INSERT INTO patchit.memberships (tenant_id, principal_id, role, active) VALUES (?, ?, ?, true)",
                tenant, principal, role.name());
        return new SessionPrincipal(principal, tenant, login, hash, role);
    }
}
