package io.muzoo.ssc.patchit.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public final class ApiSafetyFilter extends OncePerRequestFilter {
    private final WindowLimiter limiter = new WindowLimiter(30, TimeUnit.MINUTES.toNanos(1),
            10000, System::nanoTime);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain) throws ServletException, IOException {
        String path = request.getRequestURI();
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
}
