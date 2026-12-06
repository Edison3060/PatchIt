package io.muzoo.ssc.resolve.repository;

import io.muzoo.ssc.resolve.domain.Verification;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

public final class VerificationRepository {
    private final JdbcTemplate jdbc;

    public VerificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Verification> find(UUID tenantId, UUID ticketId, UUID requestId, UUID verifierId) {
        return jdbc.query("""
                SELECT verification_id, method, observed_at, recorded_at, outcome, evidence_ref,
                       policy_version, ticket_revision
                FROM resolve.verifications
                WHERE tenant_id = ? AND ticket_id = ? AND request_id = ? AND verifier_id = ?
                """, (rs, row) -> new Verification(ticketId, requestId, rs.getObject("verification_id", UUID.class),
                verifierId, Verification.Method.valueOf(rs.getString("method")),
                rs.getObject("observed_at", OffsetDateTime.class).toInstant(),
                rs.getObject("recorded_at", OffsetDateTime.class).toInstant(),
                Verification.Outcome.valueOf(rs.getString("outcome")), rs.getString("evidence_ref"),
                rs.getString("policy_version"), rs.getLong("ticket_revision")),
                tenantId, ticketId, requestId, verifierId).stream().findFirst();
    }

    public void insert(UUID tenantId, Verification result) {
        int inserted = jdbc.update("""
                INSERT INTO resolve.verifications
                    (tenant_id, ticket_id, request_id, verification_id, verifier_id, method, observed_at, recorded_at,
                     outcome, evidence_ref, policy_version, ticket_revision)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, tenantId, result.ticketId(), result.requestId(), result.verificationId(), result.verifierId(),
                result.method().name(), result.observedAt().atOffset(ZoneOffset.UTC),
                result.recordedAt().atOffset(ZoneOffset.UTC), result.outcome().name(), result.evidenceRef(),
                result.policyVersion(), result.revision());
        if (inserted != 1) {
            throw new IllegalStateException("Verification persistence failed");
        }
    }
}
