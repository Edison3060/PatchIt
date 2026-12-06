package io.muzoo.ssc.resolve.domain;

import java.time.Instant;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class SlaVerificationPolicy {
    public enum Grant { POLICY_IMPORT, TICKET_WORK, INDEPENDENT_VERIFY, RISK_APPROVE, POLICY_READ, METRICS_EXPORT }
    public enum State { TRIAGE, IN_PROGRESS, AWAITING_RETEST, RESOLVED }
    public enum Clock { UNKNOWN, ON_TIME, BREACHED }

    public record Actor(UUID tenantId, UUID userId, Set<Grant> grants) {
        public Actor {
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(userId);
            grants = Set.copyOf(grants);
        }
    }
    public record RiskAcceptance(UUID approvedBy, String reason, Instant approvedAt, Instant expiresAt) {
        public RiskAcceptance {
            Objects.requireNonNull(approvedBy);
            Objects.requireNonNull(approvedAt);
            Objects.requireNonNull(expiresAt);
            if (reason == null || reason.trim().length() < 12 || reason.length() > 500 || !expiresAt.isAfter(approvedAt)
                    || Duration.between(approvedAt, expiresAt).compareTo(Duration.ofDays(90)) > 0) {
                throw new IllegalArgumentException("Invalid bounded risk acceptance");
            }
        }
    }
    public record Snapshot(UUID tenantId, UUID ticketId, UUID sourceFindingId, List<UUID> sourceLogIds,
                           String sourcePolicyVersion, Instant importedAt, Instant dueAt, State state,
                           UUID fixClaimedBy, Instant independentlyVerifiedAt, UUID retestEvidenceId,
                           RiskAcceptance riskAcceptance) {
        public Snapshot {
            sourceLogIds = List.copyOf(sourceLogIds);
        }
        public boolean activeRiskAt(Instant at) {
            return state != State.RESOLVED && riskAcceptance != null
                    && !at.isBefore(riskAcceptance.approvedAt()) && at.isBefore(riskAcceptance.expiresAt());
        }
        public Clock clockAt(Instant at) {
            Objects.requireNonNull(at);
            if (dueAt == null) return Clock.UNKNOWN;
            Instant evaluation = state == State.RESOLVED && !at.isBefore(independentlyVerifiedAt)
                    ? independentlyVerifiedAt : at;
            return evaluation.isAfter(dueAt) ? Clock.BREACHED : Clock.ON_TIME;
        }
    }
    public record Audit(UUID tenantId, UUID actorId, UUID ticketId, String action, Instant at) { }
    private record Key(UUID tenantId, UUID ticketId) { }
    private static final class Entry {
        private final UUID tenantId;
        private final UUID ticketId;
        private final UUID sourceFindingId;
        private final List<UUID> sourceLogIds;
        private final String policyVersion;
        private final Instant importedAt;
        private final Instant dueAt;
        private State state = State.TRIAGE;
        private UUID claimant;
        private Instant verifiedAt;
        private UUID evidenceId;
        private RiskAcceptance risk;
        private Instant lastChange;

        private Entry(UUID tenantId, UUID ticketId, UUID findingId, List<UUID> logs, String version, Instant importedAt, Instant dueAt) {
            this.tenantId = tenantId;
            this.ticketId = ticketId;
            sourceFindingId = findingId;
            sourceLogIds = List.copyOf(logs);
            policyVersion = version;
            this.importedAt = importedAt;
            this.dueAt = dueAt;
            lastChange = importedAt;
        }
        private Snapshot snapshot() {
            return new Snapshot(tenantId, ticketId, sourceFindingId, sourceLogIds, policyVersion,
                importedAt, dueAt, state, claimant, verifiedAt, evidenceId, risk);
        }
    }
    private final Map<Key, Entry> entries = new HashMap<>();
    private final List<Audit> events = new ArrayList<>();

    public synchronized Snapshot register(Actor actor, UUID tenant, UUID ticket, UUID finding, List<UUID> logs,
                                          String sourcePolicyVersion, Instant importedAt, Instant sourceDueAt) {
        authorize(actor, tenant, Grant.POLICY_IMPORT);
        Objects.requireNonNull(ticket);
        Objects.requireNonNull(finding);
        Objects.requireNonNull(importedAt);
        List<UUID> safeLogs = List.copyOf(logs);
        if (safeLogs.size() > 100 || safeLogs.stream().anyMatch(Objects::isNull) ||
                safeLogs.stream().distinct().count() != safeLogs.size()) {
            throw new IllegalArgumentException("Invalid source log provenance");
        }
        if (sourcePolicyVersion != null && !sourcePolicyVersion.matches("[A-Za-z0-9._/-]{1,80}")) {
            throw new IllegalArgumentException("Invalid source policy version");
        }
        if (sourceDueAt != null && sourcePolicyVersion == null) {
            throw new IllegalArgumentException("Source deadline requires identified upstream policy");
        }
        Key key = new Key(tenant, ticket);
        Entry previous = entries.get(key);
        if (previous != null) {
            if (!previous.sourceFindingId.equals(finding) || !previous.sourceLogIds.equals(safeLogs)
                    || !Objects.equals(previous.policyVersion, sourcePolicyVersion)
                    || !previous.importedAt.equals(importedAt) || !Objects.equals(previous.dueAt, sourceDueAt)) {
                throw new IllegalStateException("Conflicting source SLA revision requires reviewed reconciliation");
            }
            return previous.snapshot();
        }
        Entry entry = new Entry(tenant, ticket, finding, safeLogs, sourcePolicyVersion, importedAt, sourceDueAt);
        entries.put(key, entry);
        audit(actor, ticket, "POLICY_REGISTERED", importedAt);
        return entry.snapshot();
    }

    public synchronized Snapshot beginWork(Actor actor, UUID tenant, UUID ticket, Instant at) {
        Entry entry = get(actor, tenant, ticket, Grant.TICKET_WORK);
        checkTime(entry, at);
        if (entry.state != State.TRIAGE) throw new IllegalStateException("Work can start only from triage");
        entry.state = State.IN_PROGRESS;
        entry.lastChange = at;
        audit(actor, ticket, "WORK_STARTED", at);
        return entry.snapshot();
    }

    public synchronized Snapshot claimFix(Actor actor, UUID tenant, UUID ticket, Instant at) {
        Entry entry = get(actor, tenant, ticket, Grant.TICKET_WORK);
        checkTime(entry, at);
        if (entry.state != State.IN_PROGRESS) throw new IllegalStateException("Claim requires work in progress");
        entry.state = State.AWAITING_RETEST;
        entry.claimant = actor.userId();
        entry.evidenceId = null;
        entry.lastChange = at;
        audit(actor, ticket, "FIX_CLAIMED_NOT_VERIFIED", at);
        return entry.snapshot();
    }

    public synchronized Snapshot retest(Actor actor, UUID tenant, UUID ticket, UUID independentEvidence,
                                        boolean passed, Instant at) {
        Entry entry = get(actor, tenant, ticket, Grant.INDEPENDENT_VERIFY);
        checkTime(entry, at);
        Objects.requireNonNull(independentEvidence);
        if (entry.state != State.AWAITING_RETEST || entry.claimant == null) {
            throw new IllegalStateException("No outstanding fix claim to independently verify");
        }
        if (actor.userId().equals(entry.claimant)) {
            throw new SecurityException("Fix claimant cannot independently verify their own claim");
        }
        entry.lastChange = at;
        entry.evidenceId = independentEvidence;
        if (passed) {
            entry.state = State.RESOLVED;
            entry.verifiedAt = at;
        } else {
            entry.state = State.IN_PROGRESS;
            entry.claimant = null;
            entry.verifiedAt = null;
        }
        audit(actor, ticket, passed ? "INDEPENDENT_RETEST_PASSED" : "INDEPENDENT_RETEST_FAILED", at);
        return entry.snapshot();
    }

    public synchronized Snapshot acceptRisk(Actor actor, UUID tenant, UUID ticket, String reason,
                                            Instant expiresAt, Instant at) {
        Entry entry = get(actor, tenant, ticket, Grant.RISK_APPROVE);
        checkTime(entry, at);
        if (entry.state == State.RESOLVED) throw new IllegalStateException("Resolved item cannot receive an active risk waiver");
        if (actor.userId().equals(entry.claimant)) {
            throw new SecurityException("Fix claimant cannot approve their own risk exception");
        }
        RiskAcceptance candidate = new RiskAcceptance(actor.userId(), reason, at, expiresAt);
        entry.risk = candidate;
        entry.lastChange = at;
        audit(actor, ticket, "TIME_BOUNDED_RISK_ACCEPTED_NOT_RESOLVED", at);
        return entry.snapshot();
    }

    public synchronized Snapshot snapshot(Actor actor, UUID tenant, UUID ticket) {
        return get(actor, tenant, ticket, Grant.POLICY_READ).snapshot();
    }

    public synchronized List<Audit> audit(Actor actor) {
        authorize(actor, actor.tenantId(), Grant.POLICY_READ);
        return events.stream().filter(event -> event.tenantId().equals(actor.tenantId())).toList();
    }

    public synchronized void pauseClock(Actor actor, UUID tenant, UUID ticket, Instant at, String reason) {
        get(actor, tenant, ticket, Grant.TICKET_WORK);
        throw new UnsupportedOperationException("SLA clock pause policy is not approved");
    }

    public synchronized void reopen(Actor actor, UUID tenant, UUID ticket, Instant at) {
        get(actor, tenant, ticket, Grant.TICKET_WORK);
        throw new UnsupportedOperationException("Verified resolution reopening policy is not approved");
    }

    private Entry get(Actor actor, UUID tenant, UUID ticket, Grant grant) {
        authorize(actor, tenant, grant);
        Entry entry = entries.get(new Key(tenant, ticket));
        if (entry == null) throw new IllegalArgumentException("Unknown ticket in tenant");
        return entry;
    }

    private void audit(Actor actor, UUID ticket, String action, Instant at) {
        events.add(new Audit(actor.tenantId(), actor.userId(), ticket, action, at));
    }

    private static void checkTime(Entry entry, Instant at) {
        Objects.requireNonNull(at);
        if (at.isBefore(entry.lastChange)) throw new IllegalArgumentException("Backdated policy change rejected");
    }

    private static void authorize(Actor actor, UUID tenant, Grant required) {
        Objects.requireNonNull(actor);
        Objects.requireNonNull(tenant);
        if (!actor.tenantId().equals(tenant) || !actor.grants().contains(required)) {
            throw new SecurityException("Forbidden tenant or grant");
        }
    }
}
