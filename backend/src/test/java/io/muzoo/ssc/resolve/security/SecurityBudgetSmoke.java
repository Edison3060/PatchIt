package io.muzoo.ssc.resolve.security;

import java.util.concurrent.atomic.AtomicLong;

public final class SecurityBudgetSmoke {
    private static int checks;

    private static void eq(int actual, int expected) {
        if (actual != expected) throw new AssertionError(actual + " != " + expected);
        checks++;
    }

    private static void yes(boolean actual, boolean expected) {
        if (actual != expected) throw new AssertionError(actual + " != " + expected);
        checks++;
    }

    public static void main(String[] args) {
        eq(SecurityBudget.rejectionCode("POST", "/api/auth/login", 4096, null, "application/x-www-form-urlencoded"), 0);
        eq(SecurityBudget.rejectionCode("POST", "/api/auth/login", 4097, null, "application/x-www-form-urlencoded"), 413);
        eq(SecurityBudget.rejectionCode("POST", "/api/tickets/abc/notes", 4097, null, "text/plain"), 413);
        eq(SecurityBudget.rejectionCode("POST", "/api/import", 2097152, null, "application/json"), 0);
        eq(SecurityBudget.rejectionCode("POST", "/api/import", 2097153, null, "application/json"), 413);
        eq(SecurityBudget.rejectionCode("POST", "/api/import", -1, "chunked", "application/json"), 411);
        eq(SecurityBudget.rejectionCode("PATCH", "/api/tickets/abc", -1, null, "application/json"), 411);
        eq(SecurityBudget.rejectionCode("POST", "/api/auth/logout", -1, null, null), 0);
        eq(SecurityBudget.rejectionCode("GET", "/api/import", -1, "chunked", "application/json"), 0);
        eq(SecurityBudget.rejectionCode("POST", "/external", 99999999, null, "application/json"), 0);
        AtomicLong now = new AtomicLong(0);
        WindowLimiter limiter = new WindowLimiter(2, 60, 2, now::get);
        yes(limiter.allow("127.0.0.1"), true);
        yes(limiter.allow("127.0.0.1"), true);
        yes(limiter.allow("127.0.0.1"), false);
        yes(limiter.allow("127.0.0.2"), true);
        yes(limiter.allow("127.0.0.3"), false);
        now.set(60);
        yes(limiter.allow("127.0.0.3"), true);
        yes(limiter.allow("127.0.0.1"), true);
        yes(limiter.allow("127.0.0.1"), true);
        yes(limiter.allow("127.0.0.1"), false);
        System.out.println("SecurityBudgetSmoke " + checks + " expected cases PASS");
    }
}
