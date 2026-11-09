package io.muzoo.ssc.patchit.web;

import io.muzoo.ssc.patchit.security.SessionPrincipal;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public final class AuthController {
    private final JdbcTemplate jdbc;

    public AuthController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("headerName", token.getHeaderName(), "token", token.getToken());
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, String>> me(Authentication authentication, HttpSession session) {
        if (authentication == null || !(authentication.getPrincipal() instanceof SessionPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        Integer active = jdbc.queryForObject("""
                SELECT count(*) FROM patchit.memberships m
                JOIN patchit.principals p ON p.principal_id = m.principal_id
                WHERE m.tenant_id = ? AND m.principal_id = ? AND m.role = ?
                AND m.active = true AND p.disabled = false
                """, Integer.class, principal.tenantId(), principal.principalId(), principal.role().name());
        if (active == null || active != 1) {
            session.invalidate();
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        Instant expiry = Instant.ofEpochMilli(session.getLastAccessedTime())
                .plusSeconds(session.getMaxInactiveInterval());
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(Map.of(
                "contractVersion", "patchit-session/0",
                "principalId", principal.principalId().toString(),
                "tenantId", principal.tenantId().toString(),
                "role", principal.role().name(),
                "expiresAt", expiry.toString()));
    }
}
