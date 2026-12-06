package io.muzoo.ssc.resolve.domain;

import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

public record Asset(UUID tenantId, UUID assetId, String externalKey, String displayLabel,
        String environment, List<String> aliases, Instant createdAt, Instant updatedAt) {
    private static final Pattern EXTERNAL_KEY = Pattern.compile("[A-Za-z0-9][A-Za-z0-9._:-]{0,119}");
    private static final Pattern ENVIRONMENT = Pattern.compile("[a-z][a-z0-9-]{0,39}");
    private static final Pattern ALIAS = Pattern.compile("[a-z0-9][a-z0-9._:-]{0,119}");
    private static final Pattern VISIBLE = Pattern.compile("\\S", Pattern.UNICODE_CHARACTER_CLASS);

    public Asset {
        Objects.requireNonNull(tenantId);
        Objects.requireNonNull(assetId);
        validateEnrollment(externalKey, displayLabel, environment);
        aliases = List.copyOf(aliases);
        aliases.forEach(Asset::validateAlias);
        if (new HashSet<>(aliases).size() != aliases.size()) {
            throw new IllegalArgumentException("Duplicate asset alias");
        }
        if (Objects.requireNonNull(updatedAt).isBefore(Objects.requireNonNull(createdAt))) {
            throw new IllegalArgumentException("Invalid asset timestamp order");
        }
    }

    public static void validateEnrollment(String key, String label, String environment) {
        validateToken(key, EXTERNAL_KEY, "Invalid external asset key");
        validateLabel(label);
        validateToken(environment, ENVIRONMENT, "Invalid asset environment");
    }

    public static void validateLabel(String label) {
        if (label == null || label.codePointCount(0, label.length()) > 200 || !VISIBLE.matcher(label).find()
                || label.indexOf(0) >= 0) {
            throw new IllegalArgumentException("Invalid asset label");
        }
    }

    public static void validateAlias(String alias) {
        validateToken(alias, ALIAS, "Invalid asset alias");
    }

    private static void validateToken(String value, Pattern pattern, String error) {
        if (value == null || !pattern.matcher(value).matches()) {
            throw new IllegalArgumentException(error);
        }
    }
}
