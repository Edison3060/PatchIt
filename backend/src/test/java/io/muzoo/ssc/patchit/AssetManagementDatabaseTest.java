package io.muzoo.ssc.patchit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import io.muzoo.ssc.patchit.service.AssetIdentityService;
import java.sql.DriverManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.aop.support.AopUtils;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

@EnabledIfEnvironmentVariable(named = "PATCHIT_ASSET_TEST_DATABASE_URL",
        matches = "jdbc:postgresql://127\\.0\\.0\\.1:[0-9]+/patchit_test_session09_[a-z0-9]+")
class AssetManagementDatabaseTest {
    private static ConfigurableApplicationContext context;
    private static JdbcTemplate jdbc;
    private static AssetIdentityService identity;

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
                "--patchit.asset-management.internal-enabled=true");
        jdbc = context.getBean(JdbcTemplate.class);
        identity = context.getBean(AssetIdentityService.class);
        assertTrue(AopUtils.isAopProxy(identity));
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
