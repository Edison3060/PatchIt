package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.domain.AssetFindingLink.SourceRevision;
import io.muzoo.ssc.patchit.domain.Ticket;
import io.muzoo.ssc.patchit.domain.Ticket.CreationOutcome;
import io.muzoo.ssc.patchit.domain.Ticket.State;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketCreationService {
    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;
    private final AssetIdentityService assets;
    private final boolean enabled;

    public TicketCreationService(JdbcTemplate jdbc, ActiveMembership memberships, AssetIdentityService assets,
            @Value("${patchit.ticket-workflow.internal-enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.memberships = memberships;
        this.assets = assets;
        this.enabled = enabled;
    }

    @Transactional
    public Ticket create(SessionPrincipal actor, UUID assetId, SourceRevision revision) {
        if (!enabled || actor == null || actor.role() != TenantRole.ADMINISTRATOR) {
            throw new SecurityException("Resource unavailable");
        }
        memberships.verifyForUpdate(actor);
        Objects.requireNonNull(revision);
        assets.lockEnrolledAsset(actor, assetId);
        UUID tenantId = actor.tenantId();
        String issuer = jdbc.query("""
                SELECT r.source_issuer
                FROM patchit.asset_finding_links l
                JOIN patchit.source_import_records r
                    USING (tenant_id, import_batch_id, source_finding_id, asset_ref)
                WHERE l.tenant_id = ? AND l.asset_id = ? AND l.import_batch_id = ?
                    AND l.source_finding_id = ? AND l.asset_ref = ?
                """, (rs, row) -> rs.getString("source_issuer"), tenantId, assetId,
                revision.importBatchId(), revision.sourceFindingId(), revision.assetRef())
                .stream().findFirst().orElseThrow(() -> new SecurityException("Resource unavailable"));
        int inserted = jdbc.update("""
                INSERT INTO patchit.tickets (tenant_id, ticket_id, asset_id, import_batch_id, source_issuer,
                    source_finding_id, binding_asset_ref, assignee_principal_id)
                SELECT a.tenant_id, ?, a.asset_id, ?, ?, ?, ?, a.owner_principal_id
                FROM patchit.assets a
                JOIN patchit.memberships m ON m.tenant_id = a.tenant_id AND m.principal_id = a.owner_principal_id
                JOIN patchit.principals p ON p.principal_id = m.principal_id
                WHERE a.tenant_id = ? AND a.asset_id = ?
                    AND m.active AND NOT p.disabled AND m.role IN ('ADMINISTRATOR', 'ASSET_OWNER')
                    AND NOT EXISTS (SELECT 1 FROM patchit.asset_retirements d
                        WHERE d.tenant_id = a.tenant_id AND d.asset_id = a.asset_id)
                ON CONFLICT (tenant_id, asset_id, source_issuer, source_finding_id) DO NOTHING
                """, UUID.randomUUID(), revision.importBatchId(), issuer, revision.sourceFindingId(),
                revision.assetRef(), tenantId, assetId);
        CreationOutcome outcome = inserted == 1 ? CreationOutcome.CREATED : CreationOutcome.REPLAYED;
        Ticket ticket = jdbc.query("""
                SELECT ticket_id, import_batch_id, binding_asset_ref, assignee_principal_id, state
                FROM patchit.tickets
                WHERE tenant_id = ? AND asset_id = ? AND source_issuer = ? AND source_finding_id = ?
                """, (rs, row) -> new Ticket(Ticket.CREATION_VERSION, tenantId,
                rs.getObject("ticket_id", UUID.class), assetId, rs.getObject("import_batch_id", UUID.class),
                issuer, revision.sourceFindingId(), rs.getString("binding_asset_ref"),
                rs.getObject("assignee_principal_id", UUID.class), State.valueOf(rs.getString("state")), outcome),
                tenantId, assetId, issuer, revision.sourceFindingId()).stream().findFirst()
                .orElseThrow(() -> new SecurityException("Resource unavailable"));
        if (!revision.importBatchId().equals(ticket.importBatchId()) || !revision.assetRef().equals(ticket.assetRef())) {
            throw new IllegalStateException("SOURCE_REVISION_CONFLICT");
        }
        if (inserted == 1) {
            int recorded = jdbc.update("""
                    INSERT INTO patchit.audit_events (tenant_id, event_id, actor_principal_id, ticket_id, event_type)
                    VALUES (?, ?, ?, ?, 'TICKET_CREATED')
                    """, tenantId, UUID.randomUUID(), actor.principalId(), ticket.ticketId());
            if (recorded != 1) {
                throw new IllegalStateException("Ticket creation audit failed");
            }
        }
        return ticket;
    }
}
