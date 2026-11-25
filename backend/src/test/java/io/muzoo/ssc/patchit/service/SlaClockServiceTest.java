package io.muzoo.ssc.patchit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.muzoo.ssc.patchit.service.SlaClockService.BusinessCalendar;
import io.muzoo.ssc.patchit.service.SlaClockService.Mode;
import io.muzoo.ssc.patchit.service.SlaClockService.PausePermit;
import io.muzoo.ssc.patchit.service.SlaClockService.Policy;
import io.muzoo.ssc.patchit.service.SlaClockService.Status;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class SlaClockServiceTest {
    @Test
    void countsBusinessTimeAcrossWeekendAndExplicitHoliday() throws Exception {
        var fixture = new JsonMapper().readTree(Files.readString(
                Path.of("../contracts/fixtures/session-13/clock-policy-valid.json")));
        var calendar = fixture.get("calendar");
        var days = EnumSet.noneOf(DayOfWeek.class);
        calendar.get("workingDays").forEach(value -> days.add(DayOfWeek.valueOf(value.asString())));
        var holidays = new HashSet<LocalDate>();
        calendar.get("holidays").forEach(value -> holidays.add(LocalDate.parse(value.asString())));
        var policy = new Policy(fixture.get("policyVersion").asString(),
                Mode.valueOf(fixture.get("mode").asString()),
                new BusinessCalendar(ZoneId.of(calendar.get("zoneId").asString()), days,
                        LocalTime.parse(calendar.get("opensAt").asString()),
                        LocalTime.parse(calendar.get("closesAt").asString()), holidays));
        var clock = new FakeClock("2026-11-27T16:00:00Z");
        var service = new SlaClockService(clock);
        var state = service.start(policy);

        clock.set("2026-11-29T11:00:00Z");
        assertEquals(Duration.ofHours(1), service.snapshot(state).accrued());
        clock.set("2026-11-30T16:00:00Z");
        assertEquals(Duration.ofHours(1), service.snapshot(state).accrued());
        clock.set("2026-12-01T11:00:00Z");
        var snapshot = service.snapshot(state);
        assertEquals(Duration.ofHours(3), snapshot.accrued());
        assertEquals(Status.RUNNING, snapshot.status());
        assertEquals("patchit-calendar/synthetic-01", snapshot.policyVersion());
        assertEquals(Instant.parse("2026-12-01T11:00:00Z"), snapshot.asOf());
    }

    @Test
    void resumesElapsedTimeAndReopensWithoutResettingTotal() {
        var clock = new FakeClock("2026-11-24T08:00:00Z");
        var service = new SlaClockService(clock);
        var policy = new Policy("elapsed/synthetic-01", Mode.ELAPSED, null);
        var state = service.start(policy);

        clock.set("2026-11-24T09:00:00Z");
        var paused = service.pause(state, new PausePermit(policy.version(), clock.instant(),
                Instant.parse("2026-11-24T13:00:00Z")));
        clock.set("2026-11-24T10:00:00Z");
        assertEquals(Status.PAUSED, service.snapshot(paused).status());
        assertEquals(Duration.ofHours(1), service.snapshot(paused).accrued());
        var resumed = service.resume(paused);
        clock.set("2026-11-24T11:00:00Z");
        var stopped = service.stop(resumed);
        clock.set("2026-11-24T14:00:00Z");
        assertEquals(Duration.ofHours(2), service.snapshot(stopped).accrued());
        var reopened = service.reopen(stopped);
        clock.set("2026-11-24T15:00:00Z");
        assertEquals(Status.RUNNING, service.snapshot(reopened).status());
        assertEquals(Duration.ofHours(3), service.snapshot(reopened).accrued());
    }

    @Test
    void countsActualDurationAcrossDaylightSavingTransitions() {
        var policy = new Policy("business-dst/synthetic", Mode.BUSINESS,
                new BusinessCalendar(ZoneId.of("America/New_York"), Set.of(DayOfWeek.SUNDAY),
                        LocalTime.of(1, 0), LocalTime.of(4, 0), Set.of()));
        var clock = new FakeClock("2026-03-08T05:00:00Z");
        var service = new SlaClockService(clock);
        var spring = service.start(policy);
        clock.set("2026-03-08T09:00:00Z");
        assertEquals(Duration.ofHours(2), service.snapshot(spring).accrued());

        clock.set("2026-11-01T04:00:00Z");
        var autumn = service.start(policy);
        clock.set("2026-11-01T10:00:00Z");
        assertEquals(Duration.ofHours(4), service.snapshot(autumn).accrued());
    }

    private static final class FakeClock extends Clock {
        private final AtomicReference<Instant> time;
        private final ZoneId zone;

        private FakeClock(String initial) {
            this(new AtomicReference<>(Instant.parse(initial)), ZoneOffset.UTC);
        }

        private FakeClock(AtomicReference<Instant> time, ZoneId zone) {
            this.time = time;
            this.zone = zone;
        }

        void set(String instant) {
            time.set(Instant.parse(instant));
        }

        @Override
        public ZoneId getZone() {
            return zone;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new FakeClock(time, zone);
        }

        @Override
        public Instant instant() {
            return time.get();
        }
    }
}
