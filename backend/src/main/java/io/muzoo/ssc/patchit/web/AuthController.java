package io.muzoo.ssc.patchit.web;

import io.muzoo.ssc.patchit.security.ActiveMembership;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public final class AuthController {
    private final ActiveMembership memberships;

    public AuthController(ActiveMembership memberships) {
        this.memberships = memberships;
    }

    @GetMapping("/csrf")
    public ResponseEntity<Map<String, String>> csrf(CsrfToken token) {
        return ResponseEntity.ok().header("Cache-Control", "no-store")
                .body(Map.of("headerName", token.getHeaderName(), "token", token.getToken()));
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, String>> me(Authentication authentication, HttpSession session) {
        var principal = memberships.current(authentication);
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
