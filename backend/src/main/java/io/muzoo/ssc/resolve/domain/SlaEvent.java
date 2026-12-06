package io.muzoo.ssc.resolve.domain;

import java.time.Instant;
import java.util.UUID;

public record SlaEvent(UUID eventId, Kind kind, Instant recordedAt, Instant dueAt, Instant breachAt, Interval interval) {
    public enum Kind { BREACHED, RUNNING, PAUSED, STOPPED, RESOLVED, RISK_ACCEPTED }

    public enum IntervalKind { ACTIVE, PAUSE }

    public record Interval(IntervalKind kind, Instant from, Instant to) {
    }
}
