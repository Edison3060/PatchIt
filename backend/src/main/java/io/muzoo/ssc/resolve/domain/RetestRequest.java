package io.muzoo.ssc.resolve.domain;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Pattern;

public record RetestRequest(UUID ticketId, UUID requestId, UUID submitterId, UUID verifierId,
                            String evidenceRef, Instant submittedAt, long revision) {
    public static final String VERSION = "resolve-retest-request/0";
    static final long MAX_REVISION = 9_007_199_254_740_991L;
    private static final Pattern EVIDENCE = Pattern.compile("ev_[A-Za-z0-9_-]{1,64}");

    public record Command(String contractVersion, UUID requestId, Long expectedRevision,
                          UUID verifierId, String evidenceRef) {
        public Command {
            if (!VERSION.equals(contractVersion) || requestId == null || !validRevision(expectedRevision)
                    || verifierId == null || !validEvidence(evidenceRef)) {
                throw new IllegalArgumentException("INVALID_RETEST_REQUEST");
            }
        }
    }

    public record Receipt(RetestRequest request, boolean replayed) {
    }

    static boolean validRevision(Long revision) {
        return revision != null && revision >= 0 && revision < MAX_REVISION;
    }

    static boolean validEvidence(String reference) {
        return reference != null && EVIDENCE.matcher(reference).matches();
    }
}
