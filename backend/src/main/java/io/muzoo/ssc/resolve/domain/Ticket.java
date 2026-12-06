package io.muzoo.ssc.resolve.domain;

import java.util.UUID;

public record Ticket(String contractVersion, UUID tenantId, UUID ticketId, UUID assetId,
        UUID importBatchId, String sourceIssuer, UUID sourceFindingId, String assetRef,
        UUID assigneePrincipalId, State state, CreationOutcome outcome) {

    public static final String CREATION_VERSION = "resolve-ticket-creation/0";

    public enum State {
        TRIAGE, IN_PROGRESS, AWAITING_RETEST, RESOLVED, RISK_ACCEPTED
    }

    public enum CreationOutcome {
        CREATED, REPLAYED
    }
}
