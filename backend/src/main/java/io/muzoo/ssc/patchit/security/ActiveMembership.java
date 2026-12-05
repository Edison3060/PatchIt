package io.muzoo.ssc.patchit.security;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public final class ActiveMembership {
    private final JdbcTemplate jdbc;

    public ActiveMembership(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public SessionPrincipal current(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof SessionPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        verify(principal);
        return principal;
    }

    public void verifyForUpdate(SessionPrincipal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        verifyForUpdate(principal.tenantId(), principal.principalId(), principal.role());
    }

    public void verifyForUpdate(UUID tenantId, UUID principalId, TenantRole role) {
        var active = jdbc.query("""
                SELECT m.principal_id FROM patchit.memberships m
                JOIN patchit.principals p ON p.principal_id = m.principal_id
                WHERE m.tenant_id = ? AND m.principal_id = ? AND m.role = ?
                  AND m.active = true AND p.disabled = false
                FOR SHARE OF m, p
                """, (rs, index) -> rs.getObject("principal_id"),
                tenantId, principalId, role.name());
        if (active.size() != 1) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }

    public void verify(SessionPrincipal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        Integer active = jdbc.queryForObject("""
                SELECT count(*) FROM patchit.memberships m
                JOIN patchit.principals p ON p.principal_id = m.principal_id
                WHERE m.tenant_id = ? AND m.principal_id = ? AND m.role = ?
                  AND m.active = true AND p.disabled = false
                """, Integer.class, principal.tenantId(), principal.principalId(), principal.role().name());
        if (active == null || active != 1) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
    }
}
