package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public final class PostureAggregationService {
    private static final String REPORT = PosturePopulationService.sql("population.sql")
            + PosturePopulationService.sql("aggregation.sql");

    private final PosturePopulationService populations;
    private final NamedParameterJdbcTemplate jdbc;

    public PostureAggregationService(PosturePopulationService populations, JdbcTemplate jdbc) {
        this.populations = populations;
        this.jdbc = new NamedParameterJdbcTemplate(jdbc);
    }

    public Metrics measure(SessionPrincipal actor, PosturePopulation.Window window) {
        return populations.read(actor, window, (parameters, observedAt) -> jdbc.queryForObject(
                REPORT, parameters, (row, index) -> new Metrics(
                        PosturePopulationService.population(row, actor.tenantId(), window, observedAt),
                        row.getLong("open_tickets"), row.getLong("verified_closed"), row.getLong("reopened"),
                        row.getLong("observed_breaches"), row.getLong("unknown_due"), row.getLong("accepted_risks"),
                        row.getLong("exposed_assets"), row.getLong("unverified_resolutions"),
                        row.getObject("mttr_seconds", Long.class),
                        new SeverityCounts(row.getLong("critical"), row.getLong("high"), row.getLong("medium"),
                                row.getLong("low"), row.getLong("info")))));
    }

    public record SeverityCounts(long critical, long high, long medium, long low, long info) {
        public SeverityCounts {
            if (critical < 0 || high < 0 || medium < 0 || low < 0 || info < 0) {
                throw new IllegalArgumentException("Invalid posture severity counts");
            }
        }

        private long total() {
            return Math.addExact(Math.addExact(critical, high), Math.addExact(medium, Math.addExact(low, info)));
        }
    }

    public record Metrics(PosturePopulation population, long openTicketsAtCutoff, long verifiedClosedInPeriod,
            long reopenedInPeriod, long observedSlaBreachesInPeriod, long unknownDueAtCutoff,
            long riskAcceptedAtCutoff, long exposedAssetsAtCutoff, long unverifiedResolvedAtCutoff,
            Long meanVerifiedRemediationSeconds, SeverityCounts openBySeverity) {
        public static final String CONTRACT_VERSION = "patchit-posture-aggregation/0";

        public Metrics {
            Objects.requireNonNull(population);
            Objects.requireNonNull(openBySeverity);
            long tickets = population.ticketPopulation();
            if (!within(openTicketsAtCutoff, tickets) || !within(verifiedClosedInPeriod, tickets)
                    || !within(reopenedInPeriod, tickets) || !within(observedSlaBreachesInPeriod, tickets)
                    || !within(unknownDueAtCutoff, tickets) || !within(riskAcceptedAtCutoff, openTicketsAtCutoff)
                    || !within(exposedAssetsAtCutoff, Math.min(population.assetPopulation(), openTicketsAtCutoff))
                    || !within(unverifiedResolvedAtCutoff, openTicketsAtCutoff)
                    || openTicketsAtCutoff != openBySeverity.total()
                    || (verifiedClosedInPeriod == 0) != (meanVerifiedRemediationSeconds == null)
                    || meanVerifiedRemediationSeconds != null && meanVerifiedRemediationSeconds < 0) {
                throw new IllegalArgumentException("Invalid posture aggregation");
            }
        }

        public BigDecimal assetExposureRatio() {
            return population.assetPopulation() == 0 ? null : BigDecimal.valueOf(exposedAssetsAtCutoff)
                    .divide(BigDecimal.valueOf(population.assetPopulation()), 6, RoundingMode.HALF_UP);
        }

        private static boolean within(long count, long maximum) {
            return count >= 0 && count <= maximum;
        }
    }
}
