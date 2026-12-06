package io.muzoo.ssc.resolve.security;

import java.util.ArrayList;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

public final class SecurityNegativeSmoke {
    private static int checks;

    private static void check(boolean valid) {
        if (!valid) throw new AssertionError("negative check " + checks);
        checks++;
    }

    public static void main(String[] args) throws Exception {
        AtomicLong now = new AtomicLong(5);
        WindowLimiter limiter = new WindowLimiter(30, 60000000000L, 3, now::get);
        var pool = Executors.newFixedThreadPool(8);
        try {
            ArrayList<Callable<Boolean>> calls = new ArrayList<>();
            for (int i = 0; i < 70; i++) calls.add(() -> limiter.allow("10.0.0.1"));
            int accepted = 0;
            for (var future : pool.invokeAll(calls)) if (future.get()) accepted++;
            check(accepted == 30);
        } finally {
            pool.shutdownNow();
        }
        check(!limiter.allow("10.0.0.1"));
        check(limiter.allow("10.0.0.2"));
        check(limiter.allow("10.0.0.3"));
        check(!limiter.allow("10.0.0.4"));
        now.set(60000000005L);
        check(limiter.allow("10.0.0.4"));
        check(SecurityBudget.rejectionCode("POST", "/api/auth/login", 9999, null, "application/x-www-form-urlencoded") == 413);
        check(SecurityBudget.rejectionCode("POST", "/api/import", -1, "chunked", "application/json") == 411);
        System.out.println("SecurityNegativeSmoke " + checks + " expected burst/limit cases PASS");
    }
}
