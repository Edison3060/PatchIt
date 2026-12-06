package io.muzoo.ssc.resolve.domain;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class PostureMetricsAdapter {
    public static final String VERSION = "resolve-posture/0";
    private static final List<String> SEVERITIES = List.of("CRITICAL", "HIGH", "MEDIUM", "LOW", "INFO");

    public record TicketMeasure(UUID tenantId, UUID ticketId, UUID assetId, String sourceSeverity,
                                Instant importedAt, Instant sourceDueAt, SlaVerificationPolicy.State state,
                                Instant stateObservedAt, Instant independentlyVerifiedAt,
                                Instant riskAcceptedAt, Instant riskAcceptedUntil) {
        public TicketMeasure {
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(ticketId);
            Objects.requireNonNull(assetId);
            Objects.requireNonNull(importedAt);
            Objects.requireNonNull(state);
            Objects.requireNonNull(stateObservedAt);
            if (stateObservedAt.isBefore(importedAt)) {
                throw new IllegalArgumentException("Ticket state cannot predate import");
            }
            if ((riskAcceptedAt == null) != (riskAcceptedUntil == null)
                    || riskAcceptedAt != null && (riskAcceptedAt.isBefore(importedAt)
                    || !riskAcceptedUntil.isAfter(riskAcceptedAt)
                    || Duration.between(riskAcceptedAt, riskAcceptedUntil).compareTo(Duration.ofDays(90)) > 0)) {
                throw new IllegalArgumentException("Invalid risk acceptance interval");
            }
            if (!SEVERITIES.contains(sourceSeverity)) throw new IllegalArgumentException("Unknown source severity");
            if ((state == SlaVerificationPolicy.State.RESOLVED) != (independentlyVerifiedAt != null)) {
                throw new IllegalArgumentException("Resolved status requires independent retest timestamp");
            }
            if (independentlyVerifiedAt != null && independentlyVerifiedAt.isBefore(importedAt)) {
                throw new IllegalArgumentException("Verified before import");
            }
        }
    }

    public record Request(UUID tenantId, UUID snapshotId, Instant windowStart, Instant windowEnd,
                          Instant sourceDataCutoff, int assetPopulation, List<TicketMeasure> tickets) {
        public Request {
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(snapshotId);
            Objects.requireNonNull(windowStart);
            Objects.requireNonNull(windowEnd);
            Objects.requireNonNull(sourceDataCutoff);
            tickets = List.copyOf(tickets);
            if (!windowStart.isBefore(windowEnd) || sourceDataCutoff.isBefore(windowStart)
                    || sourceDataCutoff.isAfter(windowEnd) || assetPopulation < 0 || tickets.size() > 100_000) {
                throw new IllegalArgumentException("Invalid window, cutoff, denominator or ticket count");
            }
        }
    }

    public record Metrics(int ticketPopulation, int openTicketsAtCutoff, int verifiedResolvedInWindow,
                          int assetsStillVulnerableAtCutoff, int slaBreachedAtCutoff,
                          int unknownDueAtAtCutoff, int riskAcceptedActiveAtCutoff,
                          int pendingIndependentRetestAtCutoff, Long meanVerifiedRemediationSeconds,
                          Map<String, Integer> openBySeverity) { }

    public Metrics calculate(SlaVerificationPolicy.Actor actor, Request request) {
        authorize(actor, request.tenantId());
        Set<UUID> seen = new HashSet<>();
        Set<UUID> exposedAssets = new HashSet<>();
        Map<String, Integer> bySeverity = new HashMap<>();
        for (String level : SEVERITIES) bySeverity.put(level, 0);
        int population = 0;
        int open = 0;
        int verifiedInWindow = 0;
        int breached = 0;
        int unknownDue = 0;
        int risk = 0;
        int pending = 0;
        long remediatedSeconds = 0;
        for (TicketMeasure ticket : request.tickets()) {
            if (!ticket.tenantId().equals(request.tenantId())) throw new SecurityException("Cross-tenant metrics record");
            if (!seen.add(ticket.ticketId())) throw new IllegalArgumentException("Duplicate ticket in snapshot");
            if (ticket.importedAt().isAfter(request.sourceDataCutoff())) continue;
            if (ticket.stateObservedAt().isAfter(request.sourceDataCutoff())) {
                throw new IllegalArgumentException("Ticket state observed after snapshot cutoff requires historical state reconstruction");
            }
            population++;
            boolean resolved = ticket.state() == SlaVerificationPolicy.State.RESOLVED
                    && !ticket.independentlyVerifiedAt().isAfter(request.sourceDataCutoff());
            if (!resolved) {
                open++;
                exposedAssets.add(ticket.assetId());
                bySeverity.merge(ticket.sourceSeverity(), 1, Integer::sum);
                if (ticket.state() == SlaVerificationPolicy.State.AWAITING_RETEST) pending++;
                if (ticket.riskAcceptedAt() != null
                        && !ticket.riskAcceptedAt().isAfter(request.sourceDataCutoff())
                        && ticket.riskAcceptedUntil().isAfter(request.sourceDataCutoff())) risk++;
            }
            if (ticket.sourceDueAt() == null) unknownDue++;
            else if ((resolved ? ticket.independentlyVerifiedAt() : request.sourceDataCutoff()).isAfter(ticket.sourceDueAt())) breached++;
            if (resolved && !ticket.independentlyVerifiedAt().isBefore(request.windowStart())
                    && ticket.independentlyVerifiedAt().isBefore(request.windowEnd())) {
                verifiedInWindow++;
                remediatedSeconds = Math.addExact(remediatedSeconds,
                        Duration.between(ticket.importedAt(), ticket.independentlyVerifiedAt()).getSeconds());
            }
        }
        if (exposedAssets.size() > request.assetPopulation()) {
            throw new IllegalArgumentException("Vulnerable asset count exceeds declared tenant asset denominator");
        }
        return new Metrics(population, open, verifiedInWindow, exposedAssets.size(), breached,
                unknownDue, risk, pending,
                verifiedInWindow == 0 ? null : remediatedSeconds / verifiedInWindow,
                Map.copyOf(bySeverity));
    }

    public String exportJson(SlaVerificationPolicy.Actor actor, Request request) {
        Metrics m = calculate(actor, request);
        StringBuilder severity = new StringBuilder("{");
        for (int i = 0; i < SEVERITIES.size(); i++) {
            String label = SEVERITIES.get(i);
            if (i > 0) severity.append(',');
            severity.append('"').append(label).append("\":").append(m.openBySeverity().get(label));
        }
        severity.append('}');
        return "{" +
                "\"contractVersion\":\"" + VERSION + "\"," +
                "\"sourceApp\":\"Resolve\"," +
                "\"snapshotId\":\"" + request.snapshotId() + "\"," +
                "\"tenantId\":\"" + request.tenantId() + "\"," +
                "\"windowStart\":\"" + request.windowStart() + "\"," +
                "\"windowEnd\":\"" + request.windowEnd() + "\"," +
                "\"sourceDataCutoff\":\"" + request.sourceDataCutoff() + "\"," +
                "\"assetPopulation\":" + request.assetPopulation() + "," +
                "\"ticketPopulation\":" + m.ticketPopulation() + "," +
                "\"openTicketsAtCutoff\":" + m.openTicketsAtCutoff() + "," +
                "\"verifiedResolvedInWindow\":" + m.verifiedResolvedInWindow() + "," +
                "\"assetsStillVulnerableAtCutoff\":" + m.assetsStillVulnerableAtCutoff() + "," +
                "\"slaBreachedAtCutoff\":" + m.slaBreachedAtCutoff() + "," +
                "\"unknownDueAtAtCutoff\":" + m.unknownDueAtAtCutoff() + "," +
                "\"riskAcceptedActiveAtCutoff\":" + m.riskAcceptedActiveAtCutoff() + "," +
                "\"pendingIndependentRetestAtCutoff\":" + m.pendingIndependentRetestAtCutoff() + "," +
                "\"meanVerifiedRemediationSeconds\":" + (m.meanVerifiedRemediationSeconds() == null ? "null" : m.meanVerifiedRemediationSeconds()) + "," +
                "\"openBySeverity\":" + severity + "," +
                "\"completeness\":\"PROVISIONAL_UNVERIFIED\"" +
                "}";
    }

    private static void authorize(SlaVerificationPolicy.Actor actor, UUID tenant) {
        Objects.requireNonNull(actor);
        Objects.requireNonNull(tenant);
        if (!actor.tenantId().equals(tenant) || !actor.grants().contains(SlaVerificationPolicy.Grant.METRICS_EXPORT)) {
            throw new SecurityException("Metrics export requires tenant-scoped grant");
        }
    }
}
