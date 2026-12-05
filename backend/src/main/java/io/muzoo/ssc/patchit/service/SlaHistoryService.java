package io.muzoo.ssc.patchit.service;

import static io.muzoo.ssc.patchit.service.SlaTicketScope.timestamp;

import io.muzoo.ssc.patchit.domain.SlaEvent;
import io.muzoo.ssc.patchit.domain.SlaEvent.Interval;
import io.muzoo.ssc.patchit.domain.SlaEvent.IntervalKind;
import io.muzoo.ssc.patchit.domain.SlaEvent.Kind;
import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

final class SlaHistoryService {
    private static final System.Logger LOG = System.getLogger(SlaHistoryService.class.getName());

    record Report(String schemaVersion, UUID ticketId, Instant asOf, long breachCount, List<SlaEvent> events) {
        Report {
            events = List.copyOf(events);
        }
    }

    private final SlaTicketScope scope;

    SlaHistoryService(SlaTicketScope scope) {
        this.scope = Objects.requireNonNull(scope);
    }

    boolean observeBreach(SessionPrincipal actor, UUID ticketId) {
        return scope.transaction.execute(status -> {
            var ticket = scope.lock(actor, ticketId);
            Instant now = appendTime(ticket);
            Instant due = ticket.dueAt();
            return ticket.open() && due != null && now.isAfter(due)
                    && append(ticket, actor, Kind.BREACHED, now, due, null);
        });
    }

    boolean recordOutcome(SessionPrincipal actor, UUID ticketId, Kind outcome) {
        if (outcome != Kind.RESOLVED && outcome != Kind.RISK_ACCEPTED) {
            throw reject("SLA_OUTCOME_UNAVAILABLE");
        }
        return scope.transaction.execute(status -> {
            var ticket = scope.lock(actor, ticketId);
            if (!ticket.state().equals(outcome.name())) {
                throw reject("SLA_OUTCOME_UNAVAILABLE");
            }
            return append(ticket, actor, outcome, appendTime(ticket), null, null);
        });
    }

    void recordClock(SessionPrincipal actor, UUID ticketId, SlaClockService.Status observed) {
        Objects.requireNonNull(observed);
        scope.transaction.executeWithoutResult(status -> {
            var ticket = scope.lock(actor, ticketId);
            Instant now = appendTime(ticket);
            Kind kind = Kind.valueOf(observed.name());
            Optional<SlaEvent> previous = scope.jdbc.query("""
                    SELECT * FROM patchit.sla_history WHERE tenant_id = ? AND ticket_id = ?
                      AND kind IN ('RUNNING', 'PAUSED', 'STOPPED')
                    ORDER BY recorded_at DESC, event_sequence DESC LIMIT 1
                    """, SlaHistoryService::read, ticket.tenantId(), ticketId).stream().findFirst();
            Interval interval = null;
            if (previous.isEmpty()) {
                if (kind != Kind.RUNNING || !ticket.open()) {
                    throw reject("SLA_CLOCK_OBSERVATION_UNAVAILABLE");
                }
            } else {
                SlaEvent last = previous.get();
                if (last.kind() == kind || !now.isAfter(last.recordedAt())
                        || (last.kind() == Kind.STOPPED && kind != Kind.RUNNING)
                        || (!ticket.open() && kind != Kind.STOPPED)) {
                    throw reject("SLA_CLOCK_OBSERVATION_UNAVAILABLE");
                }
                interval = switch (last.kind()) {
                    case RUNNING -> new Interval(IntervalKind.ACTIVE, last.recordedAt(), now);
                    case PAUSED -> new Interval(IntervalKind.PAUSE, last.recordedAt(), now);
                    default -> null;
                };
            }
            append(ticket, actor, kind, now, null, interval);
        });
    }

    Report report(SessionPrincipal actor, UUID ticketId, Instant asOf) {
        Objects.requireNonNull(asOf);
        return scope.transaction.execute(status -> {
            var ticket = scope.lock(actor, ticketId);
            if (asOf.isAfter(scope.now())) {
                throw reject("SLA_CUTOFF_IN_FUTURE");
            }
            var events = scope.jdbc.query("""
                    SELECT * FROM patchit.sla_history WHERE tenant_id = ? AND ticket_id = ? AND recorded_at <= ?
                    ORDER BY recorded_at, event_sequence LIMIT 1001
                    """, SlaHistoryService::read, ticket.tenantId(), ticketId, timestamp(asOf.truncatedTo(ChronoUnit.MICROS)));
            if (events.size() > 1000) {
                throw reject("SLA_HISTORY_LIMIT");
            }
            long breaches = events.stream().filter(event -> event.kind() == Kind.BREACHED).count();
            return new Report("patchit-sla-history/0", ticketId, asOf, breaches, events);
        });
    }

    private Instant appendTime(SlaTicketScope.Ticket ticket) {
        Instant now = scope.now();
        Optional<Instant> last = scope.jdbc.query("""
                SELECT recorded_at FROM patchit.sla_history WHERE tenant_id = ? AND ticket_id = ?
                ORDER BY recorded_at DESC, event_sequence DESC LIMIT 1
                """, (row, index) -> instant(row, "recorded_at"),
                ticket.tenantId(), ticket.ticketId()).stream().findFirst();
        if (last.filter(now::isBefore).isPresent()) {
            throw reject("SLA_HISTORY_CLOCK_REVERSED");
        }
        return now;
    }

    private boolean append(SlaTicketScope.Ticket ticket, SessionPrincipal actor, Kind kind, Instant now,
            Instant due, Interval interval) {
        var deadline = due == null ? null : timestamp(due);
        return scope.jdbc.update("""
                INSERT INTO patchit.sla_history
                    (tenant_id, ticket_id, event_id, actor_id, kind, recorded_at, due_at, breach_at,
                        interval_kind, interval_start, interval_end)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON CONFLICT (tenant_id, ticket_id, kind)
                    WHERE kind IN ('BREACHED', 'RESOLVED', 'RISK_ACCEPTED') DO NOTHING
                """, ticket.tenantId(), ticket.ticketId(), UUID.randomUUID(), actor.principalId(), kind.name(),
                timestamp(now), deadline, deadline, interval == null ? null : interval.kind().name(),
                interval == null ? null : timestamp(interval.from()),
                interval == null ? null : timestamp(interval.to())) == 1;
    }

    private static SlaEvent read(ResultSet row, int index) throws SQLException {
        String intervalKind = row.getString("interval_kind");
        Interval interval = intervalKind == null ? null : new Interval(IntervalKind.valueOf(intervalKind),
                instant(row, "interval_start"), instant(row, "interval_end"));
        return new SlaEvent(row.getObject("event_id", UUID.class), Kind.valueOf(row.getString("kind")),
                instant(row, "recorded_at"), instant(row, "due_at"), instant(row, "breach_at"), interval);
    }

    private static Instant instant(ResultSet row, String field) throws SQLException {
        OffsetDateTime value = row.getObject(field, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private static IllegalStateException reject(String code) {
        LOG.log(System.Logger.Level.DEBUG, code);
        return new IllegalStateException(code);
    }
}
