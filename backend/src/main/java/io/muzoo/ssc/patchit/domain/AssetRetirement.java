package io.muzoo.ssc.patchit.domain;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

public record AssetRetirement(String contractVersion, UUID tenantId, UUID assetId, String status,
        UUID retiredBy, Instant retiredAt, String reason) {
    public static final String VERSION = "patchit-asset-retirement/0";
    public static final String RETIRED = "RETIRED";
    private static final Pattern VISIBLE = Pattern.compile("\\S", Pattern.UNICODE_CHARACTER_CLASS);

    public static void validateReason(String reason) {
        if (reason == null || reason.codePointCount(0, reason.length()) > 240
                || !VISIBLE.matcher(reason).find() || reason.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Invalid retirement reason");
        }
    }
}
