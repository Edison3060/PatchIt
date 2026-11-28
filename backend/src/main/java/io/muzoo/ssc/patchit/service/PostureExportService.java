package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.security.SessionPrincipal;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.stream.LongStream;
import org.springframework.stereotype.Service;
import tools.jackson.databind.cfg.JsonNodeFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

@Service
public final class PostureExportService {
    private static final String VERSION = "patchit-posture-export/0";
    private static final long MAX_COUNT = 9_007_199_254_740_991L;
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(JsonNodeFeature.WRITE_PROPERTIES_SORTED).build();

    private final PostureAggregationService aggregation;

    public PostureExportService(PostureAggregationService aggregation) {
        this.aggregation = aggregation;
    }

    public byte[] export(SessionPrincipal actor, PosturePopulation.Window window) {
        return encode(aggregation.measure(actor, window));
    }

    static byte[] encode(PostureAggregationService.Metrics metrics) {
        var p = metrics.population();
        LongStream.of(p.assetPopulation(), p.ticketPopulation(), p.excludedUnenrolledAssets(),
                p.excludedRetiredAssets(), p.excludedUnboundTickets(), p.excludedAssetTickets(),
                metrics.meanVerifiedRemediationSeconds() == null ? 0 : metrics.meanVerifiedRemediationSeconds())
                .filter(count -> count > MAX_COUNT).findAny().ifPresent(count -> {
                    throw new IllegalStateException("Posture export exceeds count limit");
                });
        var body = new Snapshot(VERSION, p.tenantId().toString(),
                new Period(p.window().start().toString(), p.window().end().toString()),
                p.sourceDataCutoff().toString(),
                new Denominator(p.assetPopulation(), p.ticketPopulation()),
                PostureAggregationService.Metrics.CONTRACT_VERSION,
                new Exclusions(p.excludedUnenrolledAssets(), p.excludedRetiredAssets(),
                        p.excludedUnboundTickets(), p.excludedAssetTickets()),
                new Summary(metrics.openTicketsAtCutoff(), metrics.verifiedClosedInPeriod(), metrics.reopenedInPeriod(),
                        metrics.observedSlaBreachesInPeriod(), metrics.unknownDueAtCutoff(), metrics.riskAcceptedAtCutoff(),
                        metrics.exposedAssetsAtCutoff(), metrics.unverifiedResolvedAtCutoff(),
                        metrics.meanVerifiedRemediationSeconds(), metrics.openBySeverity()),
                new Provenance("PatchIt", "UNSIGNED_PREVIEW", PosturePopulation.FRESHNESS));
        ObjectNode output = JSON.valueToTree(body);
        output.put("snapshotId", "sha256-" + digest(JSON.writeValueAsBytes(output)));
        return JSON.writeValueAsBytes(output);
    }

    private static String digest(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException("SHA-256 unavailable", failure);
        }
    }

    private record Snapshot(String schemaVersion, String tenantId, Period period, String sourceCutoffUtc,
            Denominator denominator, String methodology, Exclusions exclusions, Summary summary,
            Provenance provenance) {}

    private record Period(String startUtc, String endExclusiveUtc) {}

    private record Denominator(long eligibleAssets, long eligibleTickets) {}

    private record Exclusions(long unenrolledAssets, long retiredAssets, long unboundTickets,
            long outOfCohortTickets) {}

    private record Summary(long openTicketsAtCutoff, long verifiedClosedInPeriod, long reopenedInPeriod,
            long observedSlaBreachesInPeriod, long unknownDueAtCutoff, long riskAcceptedAtCutoff,
            long exposedAssetsAtCutoff, long unverifiedResolvedAtCutoff, Long meanVerifiedRemediationSeconds,
            PostureAggregationService.SeverityCounts openBySeverity) {}

    private record Provenance(String sourceApp, String assurance, String freshness) {}
}
