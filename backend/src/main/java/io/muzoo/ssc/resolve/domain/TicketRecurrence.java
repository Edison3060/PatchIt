package io.muzoo.ssc.resolve.domain;

import java.util.UUID;

public final class TicketRecurrence {
    public static final String VERSION = "resolve-ticket-recurrence/0";

    private TicketRecurrence() {
    }

    public record Command(String contractVersion, UUID occurrenceId, UUID verificationId,
                          Long expectedRevision, String evidenceRef) {
        public Command {
            if (!VERSION.equals(contractVersion) || occurrenceId == null || verificationId == null
                    || !RetestRequest.validRevision(expectedRevision) || expectedRevision < 2
                    || !RetestRequest.validEvidence(evidenceRef)) {
                throw new IllegalArgumentException("INVALID_RECURRENCE_COMMAND");
            }
        }
    }

    public record Receipt(UUID ticketId, UUID occurrenceId, UUID verificationId, long revision, boolean replayed) {
    }
}
