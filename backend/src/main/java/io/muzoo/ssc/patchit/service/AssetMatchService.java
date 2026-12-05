package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.domain.ImportedFinding;
import io.muzoo.ssc.patchit.domain.ImportedFinding.MatchStatus;
import io.muzoo.ssc.patchit.ingest.TaskParser.ParsedBatch;
import io.muzoo.ssc.patchit.ingest.TaskParser.SourceTask;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class AssetMatchService {
    public record AssetBinding(UUID tenantId, String sourceIssuer, String assetRef, UUID assetId) {
        public AssetBinding {
            Objects.requireNonNull(tenantId);
            Objects.requireNonNull(sourceIssuer);
            Objects.requireNonNull(assetRef);
            Objects.requireNonNull(assetId);
            if (sourceIssuer.isBlank() || assetRef.isBlank()) {
                throw new IllegalArgumentException("Asset binding requires a source issuer and reference");
            }
        }
    }

    public List<ImportedFinding> match(ParsedBatch batch, Collection<AssetBinding> trustedBindings) {
        Objects.requireNonNull(batch.tenantId());
        Objects.requireNonNull(batch.sourceIssuer());
        Map<String, Set<UUID>> candidatesByReference = new HashMap<>();
        for (AssetBinding binding : trustedBindings) {
            if (batch.tenantId().equals(binding.tenantId()) && batch.sourceIssuer().equals(binding.sourceIssuer())) {
                candidatesByReference.computeIfAbsent(binding.assetRef(), ref -> new HashSet<>()).add(binding.assetId());
            }
        }
        return batch.tasks().stream()
                .map(task -> match(task, candidatesByReference.getOrDefault(task.assetRef(), Set.of())))
                .toList();
    }

    private ImportedFinding match(SourceTask task, Set<UUID> candidates) {
        return switch (candidates.size()) {
            case 0 -> new ImportedFinding(task, MatchStatus.UNMATCHED, null);
            case 1 -> new ImportedFinding(task, MatchStatus.MATCHED, candidates.iterator().next());
            default -> new ImportedFinding(task, MatchStatus.AMBIGUOUS, null);
        };
    }
}
