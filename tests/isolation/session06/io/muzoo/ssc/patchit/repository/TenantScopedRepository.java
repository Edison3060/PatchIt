package io.muzoo.ssc.patchit.repository;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.util.UUID;
public final class TenantScopedRepository {
    public int changed;
    public int calls;
    int startTicketInternal(SessionPrincipal actor, UUID ticketId) {
        calls++;
        return changed;
    }
}
