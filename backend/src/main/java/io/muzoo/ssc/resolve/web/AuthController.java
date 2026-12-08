package io.muzoo.ssc.resolve.web;

import io.muzoo.ssc.resolve.security.ActiveMembership;
import io.muzoo.ssc.resolve.service.AccountRegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/auth")
public final class AuthController {
    private final ActiveMembership memberships;
    private final AccountRegistrationService registrations;
    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();

    public AuthController(ActiveMembership memberships, AccountRegistrationService registrations) {
        this.memberships = memberships;
        this.registrations = registrations;
    }

    @GetMapping("/csrf")
    public ResponseEntity<Map<String, String>> csrf(CsrfToken token) {
        return ResponseEntity.ok().header("Cache-Control", "no-store")
                .body(Map.of("headerName", token.getHeaderName(), "token", token.getToken()));
    }

    @PostMapping(path = "/register", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> register(
            @RequestBody AccountRegistrationService.RegisterRequest body,
            HttpServletRequest request, HttpServletResponse response) {
        var registered = registrations.register(body);
        HttpSession session = request.getSession(true);
        request.changeSessionId();
        var auth = UsernamePasswordAuthenticationToken.authenticated(
                registered.principal(), null, registered.principal().getAuthorities());
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        Instant expiry = Instant.ofEpochMilli(session.getLastAccessedTime())
                .plusSeconds(session.getMaxInactiveInterval());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("contractVersion", "resolve-session/0");
        payload.put("principalId", registered.principal().principalId().toString());
        payload.put("tenantId", registered.principal().tenantId().toString());
        payload.put("role", registered.principal().role().name());
        payload.put("expiresAt", expiry.toString());
        payload.put("email", registered.email());
        payload.put("displayName", registered.displayName());
        payload.put("tenantKey", registered.tenantKey());
        payload.put("defaultTeamId", registered.defaultTeamId().toString());
        return ResponseEntity.status(HttpStatus.CREATED)
                .header("Cache-Control", "no-store")
                .body(payload);
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, String>> me(Authentication authentication, HttpSession session) {
        var principal = memberships.current(authentication);
        var profile = registrations.loadProfile(principal);
        Instant expiry = Instant.ofEpochMilli(session.getLastAccessedTime())
                .plusSeconds(session.getMaxInactiveInterval());
        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("contractVersion", "resolve-session/0");
        payload.put("principalId", principal.principalId().toString());
        payload.put("tenantId", principal.tenantId().toString());
        payload.put("role", principal.role().name());
        payload.put("expiresAt", expiry.toString());
        if (profile.email() != null) {
            payload.put("email", profile.email());
        }
        if (profile.displayName() != null) {
            payload.put("displayName", profile.displayName());
        }
        if (profile.tenantKey() != null) {
            payload.put("tenantKey", profile.tenantKey());
        }
        if (profile.defaultTeamId() != null) {
            payload.put("defaultTeamId", profile.defaultTeamId().toString());
        }
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(payload);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> handleStatus(ResponseStatusException ex) {
        String message = ex.getReason() != null ? ex.getReason() : "Request failed.";
        return ResponseEntity.status(ex.getStatusCode())
                .header("Cache-Control", "no-store")
                .body(Map.of("error", message));
    }
}
