package io.muzoo.ssc.resolve.security;

import io.muzoo.ssc.resolve.service.TelemetryService;
import io.muzoo.ssc.resolve.service.TelemetryService.Operation;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public final class ApiSafetyFilter extends OncePerRequestFilter {
    private static final Pattern DETAIL = Pattern.compile("/api/tickets/[^/]{1,64}/detail");
    private static final Pattern START = Pattern.compile("/api/tickets/[^/]{1,64}/start");
    private final TelemetryService telemetry;
    private final WindowLimiter limiter;

    public ApiSafetyFilter(TelemetryService telemetry) {
        this(telemetry, 30);
    }

    @Autowired
    public ApiSafetyFilter(TelemetryService telemetry,
            @Value("${resolve.rate-limit.per-minute:30}") int rateLimitPerMinute) {
        this.telemetry = telemetry;
        this.limiter = new WindowLimiter(Math.max(1, rateLimitPerMinute), TimeUnit.MINUTES.toNanos(1),
                10000, System::nanoTime);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
        Operation operation = operation(request.getMethod(), path);
        if (operation == null) {
            applySafety(request, response, chain, path);
            return;
        }
        UUID trace = UUID.randomUUID();
        response.setHeader(TelemetryService.TRACE_HEADER, trace.toString());
        int status = 500;
        try {
            applySafety(request, response, chain, path);
            status = response.getStatus();
        } finally {
            telemetry.record(operation, status, trace);
        }
    }

    private void applySafety(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain, String path) throws ServletException, IOException {
        if (path.startsWith("/api/")) {
            if (!limiter.allow(request.getRemoteAddr())) {
                response.setStatus(429);
                response.setHeader("Retry-After", "60");
                response.setHeader("Cache-Control", "no-store");
                return;
            }
            int rejection = SecurityBudget.rejectionCode(request.getMethod(), path,
                    request.getContentLengthLong(), request.getHeader("Transfer-Encoding"),
                    request.getContentType());
            if (rejection != 0) {
                response.setStatus(rejection);
                response.setHeader("Cache-Control", "no-store");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private static Operation operation(String method, String path) {
        if ("GET".equals(method)) {
            if ("/api/tickets/board".equals(path)) return Operation.BOARD;
            if ("/api/tickets/board/search".equals(path)) return Operation.SEARCH;
            if (DETAIL.matcher(path).matches()) return Operation.DETAIL;
        }
        if ("POST".equals(method) && START.matcher(path).matches()) return Operation.START;
        return null;
    }
}
