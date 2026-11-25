package io.muzoo.ssc.patchit.service;

import static io.muzoo.ssc.patchit.service.SlaTicketScope.timestamp;

import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

final class SlaEscalationService {
    enum Result { ACKNOWLEDGED, TRANSIENT_FAILURE }
    enum State { PENDING, ACKNOWLEDGED, EXHAUSTED }

    record Policy(UUID tenantId, String version, String routeKey, int delaySeconds,
            int retrySeconds, int maxAttempts) {
        Policy {
            Objects.requireNonNull(tenantId);
            if (version == null || !version.matches("[A-Za-z0-9._/-]{1,80}")
                    || routeKey == null || !routeKey.matches("[a-z][a-z0-9_-]{0,63}")
                    || delaySeconds < 0 || delaySeconds > 2_592_000
                    || retrySeconds < 1 || retrySeconds > 86_400 || maxAttempts < 1 || maxAttempts > 5) {
                throw new IllegalArgumentException("INVALID_ESCALATION_POLICY");
            }
        }
    }

    record Item(UUID id, State state, int attempts, Instant nextAttemptAt) {
    }

    private final SlaTicketScope scope;

    SlaEscalationService(SlaTicketScope scope) {
        this.scope = Objects.requireNonNull(scope);
    }

    Optional<UUID> enqueue(SessionPrincipal actor, UUID ticketId, Policy policy) {
        Objects.requireNonNull(policy);
        return scope.transaction.execute(status -> {
            if (actor == null || !policy.tenantId().equals(actor.tenantId())) {
                throw SlaTicketScope.unavailable();
            }
            var ticket = scope.lock(actor, ticketId);
            Instant now = scope.now();
            Instant due = ticket.dueAt();
            if (!ticket.open() || due == null || now.isBefore(due.plusSeconds(policy.delaySeconds()))) {
                return Optional.empty();
            }
            return scope.jdbc.query("""
                    INSERT INTO patchit.sla_outbox (tenant_id, ticket_id, delivery_id, due_at, enqueued_at,
                        policy_version, route_key, delay_seconds, retry_seconds, max_attempts, next_attempt_at)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    ON CONFLICT (tenant_id, ticket_id) DO NOTHING
                    RETURNING delivery_id
                    """, (row, index) -> row.getObject("delivery_id", UUID.class),
                    ticket.tenantId(), ticketId, UUID.randomUUID(), timestamp(due), timestamp(now),
                    policy.version(), policy.routeKey(), policy.delaySeconds(), policy.retrySeconds(),
                    policy.maxAttempts(), timestamp(now)).stream().findFirst();
        });
    }

    Optional<Item> recordAttempt(SessionPrincipal actor, UUID ticketId, UUID deliveryId,
            int expectedAttempts, Result result) {
        Objects.requireNonNull(deliveryId);
        Objects.requireNonNull(result);
        if (expectedAttempts < 0 || expectedAttempts >= 5) {
            throw new IllegalArgumentException("INVALID_ATTEMPT_COUNTER");
        }
        return scope.transaction.execute(status -> {
            var ticket = scope.lock(actor, ticketId);
            if (!ticket.open()) {
                return Optional.empty();
            }
            var now = timestamp(scope.now());
            boolean acknowledged = result == Result.ACKNOWLEDGED;
            Optional<Item> item = scope.jdbc.query("""
                    UPDATE patchit.sla_outbox
                    SET attempts = attempts + 1,
                        state = CASE WHEN ? THEN 'ACKNOWLEDGED'
                                     WHEN attempts + 1 = max_attempts THEN 'EXHAUSTED' ELSE 'PENDING' END,
                        next_attempt_at = CASE WHEN ? OR attempts + 1 = max_attempts THEN NULL
                                              ELSE CAST(? AS timestamptz) + make_interval(secs => retry_seconds) END
                    WHERE tenant_id = ? AND ticket_id = ? AND delivery_id = ?
                      AND state = 'PENDING' AND attempts = ? AND next_attempt_at <= ?
                    RETURNING delivery_id, state, attempts, next_attempt_at
                    """, (row, index) -> {
                        OffsetDateTime next = row.getObject("next_attempt_at", OffsetDateTime.class);
                        return new Item(row.getObject("delivery_id", UUID.class),
                                State.valueOf(row.getString("state")), row.getInt("attempts"),
                                next == null ? null : next.toInstant());
                    }, acknowledged, acknowledged, now, ticket.tenantId(), ticketId, deliveryId,
                    expectedAttempts, now).stream().findFirst();
            if (item.isEmpty()) {
                System.getLogger(getClass().getName()).log(System.Logger.Level.DEBUG, "SLA_ATTEMPT_NOT_DUE");
            }
            return item;
        });
    }
}
