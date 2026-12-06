package io.muzoo.ssc.resolve.security;

import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public final class AccountDetailsService implements UserDetailsService {
    private final JdbcTemplate jdbc;

    public AccountDetailsService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        if (username == null || username.isBlank() || username.length() > 254) {
            throw new UsernameNotFoundException("Account unavailable");
        }
        List<SessionPrincipal> matches;
        if (username.contains("/")) {
            LoginScope scope;
            try {
                scope = LoginScope.parse(username);
            } catch (IllegalArgumentException invalid) {
                throw new UsernameNotFoundException("Account unavailable");
            }
            matches = jdbc.query("""
                    SELECT p.principal_id, m.tenant_id, p.password_hash, m.role
                    FROM resolve.principals p
                    JOIN resolve.memberships m ON m.principal_id = p.principal_id
                    JOIN resolve.tenants t ON t.tenant_id = m.tenant_id
                    WHERE t.tenant_key = ? AND p.login_name = ? AND p.disabled = false AND m.active = true
                    """, (rs, index) -> new SessionPrincipal(
                    (UUID) rs.getObject("principal_id"), (UUID) rs.getObject("tenant_id"),
                    username, rs.getString("password_hash"),
                    TenantRole.valueOf(rs.getString("role"))),
                    scope.tenantKey(), scope.loginName());
        } else {
            String normalized = username.trim().toLowerCase(java.util.Locale.ROOT);
            matches = jdbc.query("""
                    SELECT p.principal_id, m.tenant_id, p.password_hash, m.role
                    FROM resolve.principals p
                    JOIN resolve.memberships m ON m.principal_id = p.principal_id
                    WHERE lower(p.login_name) = ? AND p.disabled = false AND m.active = true
                    ORDER BY m.created_at ASC
                    """, (rs, index) -> new SessionPrincipal(
                    (UUID) rs.getObject("principal_id"), (UUID) rs.getObject("tenant_id"),
                    normalized, rs.getString("password_hash"),
                    TenantRole.valueOf(rs.getString("role"))),
                    normalized);
        }
        if (matches.size() != 1) {
            throw new UsernameNotFoundException("Account unavailable");
        }
        return matches.get(0);
    }
}
