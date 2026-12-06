package io.muzoo.ssc.resolve.domain;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

public record TicketActivity(long sequence, UUID activityId, UUID actorPrincipalId, Instant recordedAt,
                             Kind kind, String text, String filename, Long sizeBytes) {
    public static final String VERSION = "resolve-ticket-activity/0";
    private static final Pattern FILENAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 ._()-]{0,199}");

    public enum Kind {
        WORK_NOTE, PROPOSED_FIX, ATTACHMENT_METADATA
    }

    public record Command(String contractVersion, Kind kind, String text, String filename, Long sizeBytes) {
        public Command {
            if (!VERSION.equals(contractVersion) || kind == null) {
                throw invalid();
            }
            if (kind == Kind.ATTACHMENT_METADATA) {
                if (text != null || filename == null || !FILENAME.matcher(filename).matches()
                        || sizeBytes == null || sizeBytes < 1 || sizeBytes > 10_485_760) {
                    throw invalid();
                }
            } else if (filename != null || sizeBytes != null || text == null
                    || text.length() > 4000 || text.codePointCount(0, text.length()) > 2000
                    || text.codePoints().noneMatch(value -> value != ' ' && value != '\t' && value != '\n')
                    || text.codePoints().anyMatch(TicketActivity::invalidCharacter)) {
                throw invalid();
            }
        }
    }

    private static boolean invalidCharacter(int value) {
        return value == '<' || value == '>' || value == 127 || (value >= 0xD800 && value <= 0xDFFF)
                || (value < 32 && value != '\t' && value != '\n');
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException("INVALID_TICKET_ACTIVITY");
    }
}
