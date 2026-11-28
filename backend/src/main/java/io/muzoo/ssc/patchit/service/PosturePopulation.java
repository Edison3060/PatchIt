package io.muzoo.ssc.patchit.service;

import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.UUID;

public record PosturePopulation(UUID tenantId, Window window, Instant observedAt, long assetPopulation,
        long ticketPopulation, long excludedUnenrolledAssets, long excludedRetiredAssets,
        long excludedUnboundTickets, long excludedAssetTickets) {
    public static final String CONTRACT_VERSION = "patchit-posture-population/0";
    public static final String FRESHNESS = "SOURCE_UNVERIFIED";

    public PosturePopulation {
        Objects.requireNonNull(tenantId);
        Objects.requireNonNull(window);
        if (observedAt == null || observedAt.isBefore(window.end()) || assetPopulation < 0 || ticketPopulation < 0
                || excludedUnenrolledAssets < 0 || excludedRetiredAssets < 0 || excludedUnboundTickets < 0
                || excludedAssetTickets < 0 || assetPopulation == 0 && ticketPopulation != 0) {
            throw new IllegalArgumentException("Invalid posture population");
        }
    }

    public Instant sourceDataCutoff() {
        return window.end();
    }

    public enum Status {
        EMPTY_POPULATION, POPULATED
    }

    public Status populationStatus() {
        return assetPopulation == 0 ? Status.EMPTY_POPULATION : Status.POPULATED;
    }

    public record Window(Instant start, Instant end) {
        public Window {
            if (start == null || end == null
                    || start.isBefore(Instant.parse("0001-01-01T00:00:00Z"))
                    || !end.isBefore(Instant.parse("+10000-01-01T00:00:00Z"))) {
                throw invalid();
            }
            var month = YearMonth.from(start.atOffset(ZoneOffset.UTC));
            if (!start.equals(beginning(month)) || !end.equals(beginning(month.plusMonths(1)))) {
                throw invalid();
            }
        }

        private static IllegalArgumentException invalid() {
            return new IllegalArgumentException("Expected one complete UTC calendar month");
        }

        private static Instant beginning(YearMonth month) {
            return month.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        }
    }
}
