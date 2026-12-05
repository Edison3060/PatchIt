package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.domain.SlaRecord;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import io.muzoo.ssc.patchit.security.TenantRole;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportedSlaService {
    private final JdbcTemplate jdbc;
    private final ActiveMembership memberships;
    private final boolean enabled;

    public ImportedSlaService(JdbcTemplate jdbc, ActiveMembership memberships,
            @Value("${patchit.sla-provenance.internal-enabled:false}") boolean enabled) {
        this.jdbc = jdbc;
        this.memberships = memberships;
        this.enabled = enabled;
    }

    @Transactional
    public Optional<SlaRecord> find(SessionPrincipal actor, UUID ticketId) {
        if (!enabled || actor == null || actor.role() != TenantRole.ADMINISTRATOR) {
            throw new SecurityException("Resource unavailable");
        }
        memberships.verifyForUpdate(actor);
        return jdbc.query("""
                SELECT t.import_batch_id, t.source_issuer, t.source_finding_id, t.binding_asset_ref,
                    r.due_at, r.source_policy_version, r.source_event_at, r.received_at
                FROM patchit.tickets t
                JOIN patchit.source_import_records r
                  ON r.tenant_id = t.tenant_id AND r.import_batch_id = t.import_batch_id
                 AND r.source_issuer = t.source_issuer AND r.source_finding_id = t.source_finding_id
                 AND r.asset_ref = t.binding_asset_ref
                WHERE t.tenant_id = ? AND t.ticket_id = ?
                """, (rs, row) -> new SlaRecord(actor.tenantId(), ticketId,
                rs.getObject("import_batch_id", UUID.class), rs.getString("source_issuer"),
                rs.getObject("source_finding_id", UUID.class), rs.getString("binding_asset_ref"),
                instant(rs, "due_at"), rs.getString("source_policy_version"),
                instant(rs, "source_event_at"), instant(rs, "received_at")), actor.tenantId(), ticketId)
                .stream().findFirst();
    }

    private static Instant instant(ResultSet row, String field) throws SQLException {
        OffsetDateTime value = row.getObject(field, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }
}
