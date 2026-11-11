package io.muzoo.ssc.patchit.repository;

import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public final class AuditService {
    private final TenantScopedRepository repository;
    private final JdbcTemplate jdbc;

    public AuditService(TenantScopedRepository repository, JdbcTemplate jdbc) {
        this.repository = repository;
        this.jdbc = jdbc;
    }

    @Transactional
    public boolean startTicketInternal(SessionPrincipal actor, UUID ticketId) {
        if (ticketId == null) {
            throw new IllegalArgumentException("Invalid ticket identity");
        }
        int changed = repository.startTicketInternal(actor, ticketId);
        if (changed == 0) {
            return false;
        }
        if (changed != 1) {
            throw new IllegalStateException("Unexpected mutation count");
        }
        int recorded = jdbc.update("""
                INSERT INTO patchit.audit_events
                  (tenant_id, event_id, actor_principal_id, ticket_id, event_type)
                VALUES (?, ?, ?, ?, 'TICKET_STATE_CHANGED')
                """, actor.tenantId(), UUID.randomUUID(), actor.principalId(), ticketId);
        if (recorded != 1) {
            throw new IllegalStateException("Audit persistence failed");
        }
        return true;
    }
}
