package io.muzoo.ssc.resolve.service;

import io.muzoo.ssc.resolve.security.SessionPrincipal;
import io.muzoo.ssc.resolve.security.TenantRole;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountRegistrationService {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[a-zA-Z0-9][a-zA-Z0-9._+-]{0,63}@[a-zA-Z0-9][a-zA-Z0-9.-]{0,180}\\.[a-zA-Z]{2,24}$");

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;

    public AccountRegistrationService(JdbcTemplate jdbc, PasswordEncoder passwordEncoder) {
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    public record RegisterRequest(String email, String password, String displayName, String organizationName) {
    }

    public record RegisteredAccount(SessionPrincipal principal, String email, String displayName,
                                    String tenantKey, UUID defaultTeamId) {
    }

    public record AccountProfile(String email, String displayName, String tenantKey, UUID defaultTeamId) {
    }

    @Transactional
    public RegisteredAccount register(RegisterRequest request) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Registration payload is required.");
        }
        String email = normalizeEmail(request.email());
        String password = request.password();
        if (password == null || password.length() < 12 || password.length() > 128) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Password must be between 12 and 128 characters.");
        }
        String displayName = normalizeOptional(request.displayName(), 120, email.substring(0, email.indexOf('@')));
        String orgRaw = normalizeOptional(request.organizationName(), 80, displayName + " Workspace");
        String tenantKey = buildTenantKey(orgRaw);

        Boolean exists = jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM resolve.principals WHERE lower(login_name) = ?)",
                Boolean.class, email);
        if (Boolean.TRUE.equals(exists)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account with this email already exists.");
        }

        UUID tenantId = UUID.randomUUID();
        UUID principalId = UUID.randomUUID();
        UUID defaultTeamId = UUID.randomUUID();
        String hash = passwordEncoder.encode(password);

        try {
            jdbc.update("INSERT INTO resolve.tenants (tenant_id, tenant_key) VALUES (?, ?)",
                    tenantId, tenantKey);
            jdbc.update("""
                    INSERT INTO resolve.principals (principal_id, login_name, password_hash, disabled, display_name)
                    VALUES (?, ?, ?, false, ?)
                    """, principalId, email, hash, displayName);
            jdbc.update("""
                    INSERT INTO resolve.memberships (tenant_id, principal_id, role, active)
                    VALUES (?, ?, ?, true)
                    """, tenantId, principalId, TenantRole.ADMINISTRATOR.name());
            jdbc.update("""
                    INSERT INTO resolve.asset_owner_teams (tenant_id, team_id, team_name)
                    VALUES (?, ?, ?)
                    """, tenantId, defaultTeamId, "Default Remediation Team");
        } catch (DuplicateKeyException conflict) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "An account with this email already exists.");
        }

        SessionPrincipal principal = new SessionPrincipal(
                principalId, tenantId, email, hash, TenantRole.ADMINISTRATOR);
        return new RegisteredAccount(principal, email, displayName, tenantKey, defaultTeamId);
    }

    public AccountProfile loadProfile(SessionPrincipal principal) {
        var rows = jdbc.query("""
                SELECT p.login_name, p.display_name, t.tenant_key,
                       (SELECT team_id FROM resolve.asset_owner_teams
                        WHERE tenant_id = ? ORDER BY team_id LIMIT 1) AS default_team_id
                FROM resolve.principals p
                JOIN resolve.tenants t ON t.tenant_id = ?
                WHERE p.principal_id = ?
                """, (rs, rowNum) -> new AccountProfile(
                rs.getString("login_name"),
                rs.getString("display_name"),
                rs.getString("tenant_key"),
                rs.getObject("default_team_id", UUID.class)),
                principal.tenantId(), principal.tenantId(), principal.principalId());
        if (rows.isEmpty()) {
            return new AccountProfile(principal.getUsername(), null, null, null);
        }
        return rows.get(0);
    }

    static String normalizeEmail(String raw) {
        if (raw == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid email address is required.");
        }
        String email = raw.trim().toLowerCase(Locale.ROOT);
        if (email.length() > 254 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A valid email address is required.");
        }
        return email;
    }

    private static String normalizeOptional(String raw, int maxLen, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback.length() > maxLen ? fallback.substring(0, maxLen) : fallback;
        }
        String trimmed = raw.trim();
        return trimmed.length() > maxLen ? trimmed.substring(0, maxLen) : trimmed;
    }

    static String buildTenantKey(String orgName) {
        String slug = orgName.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "workspace";
        }
        if (slug.length() > 48) {
            slug = slug.substring(0, 48);
        }
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        return slug + "-" + suffix;
    }
}
