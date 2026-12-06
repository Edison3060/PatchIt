package io.muzoo.ssc.resolve.repository;
import io.muzoo.ssc.resolve.security.SessionPrincipal;
import java.util.UUID;
public final class TenantScopedRepository {
    public int changed;
    public int calls;
    int startTicketInternal(SessionPrincipal actor, UUID ticketId) {
        calls++;
        return changed;
    }
}
