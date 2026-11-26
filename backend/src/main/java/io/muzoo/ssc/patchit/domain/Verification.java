package io.muzoo.ssc.patchit.domain;

import java.time.Instant;
import java.util.UUID;

public record Verification(UUID ticketId, UUID requestId, UUID verificationId, UUID verifierId, Method method,
                           Instant observedAt, Instant recordedAt, Outcome outcome, String evidenceRef,
                           String policyVersion, long revision) {
    public static final String VERSION = "patchit-independent-verification/0";
    public static final String POLICY_VERSION = "patchit-retest-policy/0";

    public enum Method {
        MANUAL_REVIEW, RETEST_REPORT
    }

    public enum Outcome {
        PASSED, FAILED
    }

    public record Command(String contractVersion, UUID verificationId, UUID requestId, Long expectedRevision,
                          Method method, Instant observedAt, Outcome outcome, String evidenceRef, String policyVersion) {
        public Command {
            if (!VERSION.equals(contractVersion) || verificationId == null || requestId == null
                    || !RetestRequest.validRevision(expectedRevision) || expectedRevision == 0
                    || method == null || observedAt == null || observedAt.getNano() % 1_000 != 0
                    || outcome == null || !RetestRequest.validEvidence(evidenceRef)
                    || !POLICY_VERSION.equals(policyVersion)) {
                throw new IllegalArgumentException("INVALID_VERIFICATION_COMMAND");
            }
        }
    }

    public record Receipt(Verification verification, boolean replayed) {
    }
}
