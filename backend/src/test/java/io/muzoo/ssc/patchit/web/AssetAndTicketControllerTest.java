package io.muzoo.ssc.patchit.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.muzoo.ssc.patchit.domain.Ticket.State;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AssetAndTicketControllerTest {
    @Test
    void requestRecordsHoldExpectedFields() {
        UUID assetId = UUID.randomUUID();
        UUID batchId = UUID.randomUUID();
        UUID findingId = UUID.randomUUID();
        var createAsset = new AssetManagementController.CreateAssetRequest(
                "api-gw-01", "API Gateway", "PROD", null, "INTERNAL");
        assertEquals("api-gw-01", createAsset.externalKey());
        assertEquals("PROD", createAsset.environment());

        var createTicket = new TicketManagementController.CreateTicketRequest(
                assetId, batchId, findingId, "api-gw-01");
        assertEquals(assetId, createTicket.assetId());

        var transition = new TicketManagementController.TransitionRequest(
                0L, State.TRIAGE, State.IN_PROGRESS, null);
        assertEquals(State.IN_PROGRESS, transition.toState());

        var resolve = new TicketManagementController.ResolveRequest(2L, "PASSED", "Patched and verified");
        assertNotNull(resolve.note());
    }
}
