package io.muzoo.ssc.resolve.service;

import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Set;

final class SlaClockService {
    enum Mode { ELAPSED, BUSINESS }
    enum Status { RUNNING, PAUSED, STOPPED }

    record BusinessCalendar(ZoneId zone, Set<DayOfWeek> workingDays, LocalTime opensAt,
            LocalTime closesAt, Set<LocalDate> holidays) {
        BusinessCalendar {
            Objects.requireNonNull(zone);
            Objects.requireNonNull(opensAt);
            Objects.requireNonNull(closesAt);
            workingDays = Set.copyOf(workingDays);
            holidays = Set.copyOf(holidays);
            if (workingDays.isEmpty() || holidays.size() > 3660 || zone.getId().length() > 80
                    || !opensAt.isBefore(closesAt) || !opensAt.truncatedTo(ChronoUnit.MINUTES).equals(opensAt)
                    || !closesAt.truncatedTo(ChronoUnit.MINUTES).equals(closesAt)) {
                throw new IllegalArgumentException("INVALID_BUSINESS_CALENDAR");
            }
        }

        private Duration between(Instant from, Instant to) {
            LocalDate first = from.atZone(zone).toLocalDate();
            LocalDate last = to.atZone(zone).toLocalDate();
            long days = ChronoUnit.DAYS.between(first, last);
            if (days > 3660) {
                throw new IllegalArgumentException("BUSINESS_SEGMENT_REQUIRES_REVIEW");
            }
            Duration total = Duration.ZERO;
            for (long offset = 0; offset <= days; offset++) {
                LocalDate date = first.plusDays(offset);
                if (workingDays.contains(date.getDayOfWeek()) && !holidays.contains(date)) {
                    Instant open = date.atTime(opensAt).atZone(zone).toInstant();
                    Instant close = date.atTime(closesAt).atZone(zone).toInstant();
                    Instant start = from.isAfter(open) ? from : open;
                    Instant end = to.isBefore(close) ? to : close;
                    if (end.isAfter(start)) {
                        total = total.plus(Duration.between(start, end));
                    }
                }
            }
            return total;
        }
    }

    record Policy(String version, Mode mode, BusinessCalendar calendar) {
        Policy {
            Objects.requireNonNull(mode);
            if (version == null || !version.matches("[A-Za-z0-9._/-]{1,80}")
                    || (mode == Mode.BUSINESS) != (calendar != null)) {
                throw new IllegalArgumentException("INVALID_CLOCK_POLICY");
            }
        }

        private Duration between(Instant from, Instant to) {
            return mode == Mode.ELAPSED ? Duration.between(from, to) : calendar.between(from, to);
        }
    }

    record PausePermit(String policyVersion, Instant issuedAt, Instant expiresAt) {
        PausePermit {
            Objects.requireNonNull(policyVersion);
            Objects.requireNonNull(issuedAt);
            Objects.requireNonNull(expiresAt);
            if (!issuedAt.isBefore(expiresAt)) {
                throw new IllegalArgumentException("INVALID_PAUSE_WINDOW");
            }
        }
    }

    record State(Policy policy, Status status, Duration accrued, Instant changedAt, Instant pauseExpiresAt) {
        State {
            Objects.requireNonNull(policy);
            Objects.requireNonNull(status);
            Objects.requireNonNull(accrued);
            Objects.requireNonNull(changedAt);
            if (accrued.isNegative() || (status == Status.PAUSED) != (pauseExpiresAt != null)
                    || (pauseExpiresAt != null && !changedAt.isBefore(pauseExpiresAt))) {
                throw new IllegalArgumentException("INVALID_CLOCK_STATE");
            }
        }

        private Status statusAt(Instant at) {
            return status == Status.PAUSED && !at.isBefore(pauseExpiresAt) ? Status.RUNNING : status;
        }

        private Duration accruedAt(Instant at) {
            if (statusAt(at) != Status.RUNNING) {
                return accrued;
            }
            Instant activeFrom = status == Status.PAUSED ? pauseExpiresAt : changedAt;
            return accrued.plus(policy.between(activeFrom, at));
        }
    }

    record Snapshot(String policyVersion, Mode mode, Status status, Duration accrued, Instant asOf) {
    }

    private final Clock clock;

    SlaClockService(Clock clock) {
        this.clock = Objects.requireNonNull(clock);
    }

    State start(Policy policy) {
        return new State(policy, Status.RUNNING, Duration.ZERO, clock.instant(), null);
    }

    Snapshot snapshot(State state) {
        Instant now = currentTime(state);
        return new Snapshot(state.policy().version(), state.policy().mode(), state.statusAt(now),
                state.accruedAt(now), now);
    }

    State pause(State state, PausePermit permit) {
        Instant now = currentTime(state);
        requireStatus(state.statusAt(now), Status.RUNNING);
        if (permit == null || !state.policy().version().equals(permit.policyVersion())
                || now.isBefore(permit.issuedAt()) || !now.isBefore(permit.expiresAt())) {
            throw new IllegalArgumentException("PAUSE_PERMIT_UNAVAILABLE");
        }
        return new State(state.policy(), Status.PAUSED, state.accruedAt(now), now, permit.expiresAt());
    }

    State resume(State state) {
        Instant now = currentTime(state);
        requireStatus(state.status(), Status.PAUSED);
        return new State(state.policy(), Status.RUNNING, state.accruedAt(now), now, null);
    }

    State stop(State state) {
        Instant now = currentTime(state);
        if (state.status() == Status.STOPPED) {
            throw new IllegalStateException("CLOCK_TRANSITION_UNAVAILABLE");
        }
        return new State(state.policy(), Status.STOPPED, state.accruedAt(now), now, null);
    }

    State reopen(State state) {
        Instant now = currentTime(state);
        requireStatus(state.status(), Status.STOPPED);
        return new State(state.policy(), Status.RUNNING, state.accrued(), now, null);
    }

    private Instant currentTime(State state) {
        Instant now = clock.instant();
        if (now.isBefore(state.changedAt())) {
            throw new IllegalStateException("CLOCK_BEFORE_LAST_TRANSITION");
        }
        return now;
    }

    private static void requireStatus(Status actual, Status required) {
        if (actual != required) {
            throw new IllegalStateException("CLOCK_TRANSITION_UNAVAILABLE");
        }
    }
}
