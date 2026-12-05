package io.muzoo.ssc.patchit;

import java.util.Map;

public final class RequiredConfiguration {
    private RequiredConfiguration() {
    }

    public static void verify(Map<String, String> values) {
        require(values, "SPRING_DATASOURCE_USERNAME");
        require(values, "SPRING_DATASOURCE_PASSWORD");
        String url = require(values, "SPRING_DATASOURCE_URL");
        if (!url.startsWith("jdbc:postgresql://")) {
            throw new IllegalStateException("SPRING_DATASOURCE_URL must be a PostgreSQL JDBC URL");
        }
        String secret = require(values, "APP_SESSION_SECRET");
        if (secret.length() < 32 || secret.equalsIgnoreCase("changeme") || secret.equalsIgnoreCase("replace-me")) {
            throw new IllegalStateException("APP_SESSION_SECRET is not sufficiently configured");
        }
        String origins = require(values, "APP_CORS_ORIGINS");
        if (origins.contains("*")) {
            throw new IllegalStateException("APP_CORS_ORIGINS must be explicitly restricted");
        }
    }

    private static String require(Map<String, String> values, String key) {
        String value = values.get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(key + " is required");
        }
        return value;
    }
}
