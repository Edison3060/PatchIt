package io.muzoo.ssc.resolve;

import java.util.HashMap;
import java.util.Map;

public final class RequiredConfigurationSmoke {
    public static void main(String[] args) {
        Map<String, String> good = new HashMap<>(Map.of(
                "SPRING_DATASOURCE_URL", "jdbc:postgresql://localhost:5432/resolve",
                "SPRING_DATASOURCE_USERNAME", "resolve_test",
                "SPRING_DATASOURCE_PASSWORD", "local-synthetic-password",
                "APP_SESSION_SECRET", "0123456789abcdef0123456789abcdef",
                "APP_CORS_ORIGINS", "http://localhost:5173"));
        RequiredConfiguration.verify(good);
        int tests = 1;
        for (String key : good.keySet()) {
            Map<String, String> invalid = new HashMap<>(good);
            invalid.remove(key);
            reject(invalid);
            tests++;
        }
        Map<String, String> invalid = new HashMap<>(good);
        invalid.put("APP_SESSION_SECRET", "short");
        reject(invalid);
        tests++;
        invalid = new HashMap<>(good);
        invalid.put("APP_CORS_ORIGINS", "*");
        reject(invalid);
        tests++;
        invalid = new HashMap<>(good);
        invalid.put("SPRING_DATASOURCE_URL", "jdbc:h2:mem:local");
        reject(invalid);
        tests++;
        System.out.println("RequiredConfigurationSmoke PASS checks=" + tests);
    }

    private static void reject(Map<String, String> invalid) {
        try {
            RequiredConfiguration.verify(invalid);
            throw new AssertionError("Expected configuration rejection");
        } catch (IllegalStateException expected) {
            if (expected.getMessage().contains("local-synthetic-password")) {
                throw new AssertionError("Secret leaked", expected);
            }
        }
    }
}
