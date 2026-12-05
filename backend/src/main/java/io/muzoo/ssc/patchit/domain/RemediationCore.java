package io.muzoo.ssc.patchit.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class RemediationCore {
    public enum Permission { ASSET_MAP, TASK_IMPORT, TICKET_READ }
    public enum Status { TRIAGE }

    public record Actor(UUID tenantId, UUID userId, Set<Permission> permissions) {
        public Actor {
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(userId);
            permissions = Set.copyOf(permissions);
        }
    }

    public record Asset(UUID tenantId, UUID assetId, String label) {
        public Asset {
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(assetId);
            if (label == null || label.isBlank() || label.length() > 200) {
                throw new IllegalArgumentException("Invalid asset label");
            }
        }
    }

    public record Finding(UUID tenantId, String producerNamespace, UUID sourceFindingId,
                          List<UUID> sourceLogIds, String severity, BigDecimal cvssScore) {
        public Finding {
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(sourceFindingId);
            if (producerNamespace == null || !producerNamespace.matches("[A-Za-z0-9._-]{1,120}")) {
                throw new IllegalArgumentException("Invalid producer namespace");
            }
            sourceLogIds = List.copyOf(sourceLogIds);
            if (sourceLogIds.size() > 100 || new HashSet<>(sourceLogIds).size() != sourceLogIds.size()) {
                throw new IllegalArgumentException("Invalid source log identifiers");
            }
            if (!Set.of("CRITICAL", "HIGH", "MEDIUM", "LOW", "INFO").contains(severity)) {
                throw new IllegalArgumentException("Invalid source severity");
            }
            if (cvssScore == null || cvssScore.compareTo(BigDecimal.ZERO) < 0
                    || cvssScore.compareTo(BigDecimal.TEN) > 0) {
                throw new IllegalArgumentException("Invalid source score");
            }
        }
    }

    public record Task(Finding finding, List<UUID> assetIds) {
        public Task {
            Objects.requireNonNull(finding);
            assetIds = List.copyOf(assetIds);
            if (assetIds.isEmpty() || assetIds.size() > 100
                    || new HashSet<>(assetIds).size() != assetIds.size()) {
                throw new IllegalArgumentException("Invalid approved asset mapping");
            }
        }
    }

    public record Batch(UUID tenantId, UUID exportId, String sourceApp, List<Task> tasks) {
        public Batch {
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(exportId);
            if (!"JudgeIt".equals(sourceApp)) {
                throw new SecurityException("Only JudgeIt offline task files are accepted");
            }
            tasks = List.copyOf(tasks);
            if (tasks.isEmpty() || tasks.size() > 1000) {
                throw new IllegalArgumentException("Invalid task batch size");
            }
        }
    }

    public record TicketKey(UUID tenantId, String producerNamespace, UUID sourceFindingId, UUID assetId) { }
    public record Ticket(UUID ticketId, TicketKey key, Status status) { }
    public record Audit(UUID tenantId, UUID actorId, String action, UUID subjectId) { }

    private record FindingKey(UUID tenantId, String producerNamespace, UUID sourceFindingId) { }

    private final Map<UUID, Asset> assets = new HashMap<>();
    private final Map<FindingKey, Finding> findings = new HashMap<>();
    private final Map<TicketKey, Ticket> tickets = new LinkedHashMap<>();
    private final List<Audit> events = new ArrayList<>();

    public synchronized Asset createAsset(Actor actor, String label) {
        require(actor, actor.tenantId(), Permission.ASSET_MAP);
        Asset asset = new Asset(actor.tenantId(), UUID.randomUUID(), label);
        assets.put(asset.assetId(), asset);
        events.add(new Audit(actor.tenantId(), actor.userId(), "ASSET_CREATED", asset.assetId()));
        return asset;
    }

    public synchronized List<Ticket> importTasks(Actor actor, Batch batch) {
        require(actor, batch.tenantId(), Permission.TASK_IMPORT);
        Map<FindingKey, Finding> proposed = new HashMap<>();
        Set<TicketKey> unique = new HashSet<>();
        List<TicketKey> order = new ArrayList<>();
        for (Task task : batch.tasks()) {
            Finding finding = task.finding();
            if (!finding.tenantId().equals(batch.tenantId())) {
                throw new SecurityException("Cross-tenant source finding rejected");
            }
            FindingKey findingKey = new FindingKey(finding.tenantId(), finding.producerNamespace(), finding.sourceFindingId());
            Finding existing = findings.get(findingKey);
            Finding candidate = proposed.putIfAbsent(findingKey, finding);
            if (existing != null && !equivalent(existing, finding)
                    || candidate != null && !equivalent(candidate, finding)) {
                throw new IllegalStateException("Conflicting upstream finding requires review");
            }
            for (UUID assetId : task.assetIds()) {
                Asset asset = assets.get(assetId);
                if (asset == null || !asset.tenantId().equals(actor.tenantId())) {
                    throw new SecurityException("Unknown or cross-tenant asset; manual mapping required");
                }
                TicketKey key = new TicketKey(batch.tenantId(), finding.producerNamespace(), finding.sourceFindingId(), assetId);
                if (!unique.add(key)) {
                    throw new IllegalArgumentException("Duplicate mapping in one import");
                }
                order.add(key);
            }
        }
        proposed.forEach(findings::putIfAbsent);
        List<Ticket> result = new ArrayList<>();
        for (TicketKey key : order) {
            Ticket ticket = tickets.get(key);
            if (ticket == null) {
                ticket = new Ticket(UUID.randomUUID(), key, Status.TRIAGE);
                tickets.put(key, ticket);
                events.add(new Audit(actor.tenantId(), actor.userId(), "TICKET_CREATED", ticket.ticketId()));
            }
            result.add(ticket);
        }
        return List.copyOf(result);
    }

    private static boolean equivalent(Finding first, Finding second) {
        return first.tenantId().equals(second.tenantId())
                && first.producerNamespace().equals(second.producerNamespace())
                && first.sourceFindingId().equals(second.sourceFindingId())
                && first.sourceLogIds().equals(second.sourceLogIds())
                && first.severity().equals(second.severity())
                && first.cvssScore().compareTo(second.cvssScore()) == 0;
    }

    public synchronized List<Ticket> tickets(Actor actor) {
        require(actor, actor.tenantId(), Permission.TICKET_READ);
        return tickets.values().stream().filter(t -> t.key().tenantId().equals(actor.tenantId())).toList();
    }

    public synchronized List<Audit> audit(Actor actor) {
        require(actor, actor.tenantId(), Permission.TICKET_READ);
        return events.stream().filter(e -> e.tenantId().equals(actor.tenantId())).toList();
    }

    public synchronized Finding finding(Actor actor, String producerNamespace, UUID sourceFindingId) {
        require(actor, actor.tenantId(), Permission.TICKET_READ);
        return findings.get(new FindingKey(actor.tenantId(), producerNamespace, sourceFindingId));
    }

    private static void require(Actor actor, UUID tenantId, Permission permission) {
        Objects.requireNonNull(actor);
        if (!actor.tenantId().equals(tenantId) || !actor.permissions().contains(permission)) {
            throw new SecurityException("Forbidden tenant or permission");
        }
    }
}
