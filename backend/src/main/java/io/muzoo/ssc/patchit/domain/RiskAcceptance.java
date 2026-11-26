package io.muzoo.ssc.patchit.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

public record RiskAcceptance(UUID ticketId, UUID acceptanceId, long ticketRevision, UUID approverId, UUID ownerId,
                             Instant approvedAt, Instant expiresAt) {
    public static final String VERSION = "patchit-risk-acceptance/0";
    public static final Duration MAX_DURATION = Duration.ofDays(90);

    public record Command(String contractVersion, UUID acceptanceId, Long expectedRevision,
                          UUID ownerId, String reason, Instant expiresAt) {
        public Command {
            if (!VERSION.equals(contractVersion) || acceptanceId == null || ownerId == null
                    || !RetestRequest.validRevision(expectedRevision) || !validReason(reason)
                    || expiresAt == null || expiresAt.getNano() % 1_000 != 0) {
                throw new IllegalArgumentException("INVALID_RISK_COMMAND");
            }
            reason = reason.strip();
        }
    }

    public record Receipt(RiskAcceptance acceptance, boolean replayed) {
    }

    public Instant recertificationDueAt() {
        return expiresAt;
    }

    private static boolean validReason(String reason) {
        if (reason == null || reason.codePointCount(0, reason.length()) > 500) {
            return false;
        }
        String trimmed = reason.strip();
        return trimmed.codePointCount(0, trimmed.length()) >= 12
                && trimmed.codePoints().anyMatch(cp -> !Character.isWhitespace(cp) && !Character.isSpaceChar(cp))
                && reason.codePoints().noneMatch(cp -> Character.isISOControl(cp) || cp == '<' || cp == '>'
                        || cp == 0x2028 || cp == 0x2029);
    }
}
