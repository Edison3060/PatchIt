package io.muzoo.ssc.patchit.service;

import io.muzoo.ssc.patchit.domain.ImportedFinding.MatchStatus;
import io.muzoo.ssc.patchit.ingest.TaskParser;
import io.muzoo.ssc.patchit.ingest.TaskParser.ParsedBatch;
import io.muzoo.ssc.patchit.service.AssetMatchService.AssetBinding;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class ImportPreviewService {
    public static final String VERSION = "patchit-import-preview/0";
    private final TaskParser parser = new TaskParser();
    private final AssetMatchService matcher = new AssetMatchService();

    public sealed interface Result permits Preview, Rejected {
    }

    public enum Status {
        READY_FOR_REVIEW, REJECTED
    }

    public enum ErrorCode {
        INVALID_FILE, SOURCE_NOT_AUTHORIZED
    }

    public record Preview(String contractVersion, Status status, String sourceIssuer, UUID exportId,
            int accepted, int skipped, int conflicts, int ticketCandidateCount, List<Finding> findings)
            implements Result {
        public Preview {
            findings = List.copyOf(findings);
        }
    }

    public record Rejected(String contractVersion, Status status, ErrorCode code) implements Result {
    }

    public record Finding(UUID sourceFindingId, List<UUID> sourceLogIds, MatchStatus status, UUID assetId) {
        public Finding {
            sourceLogIds = List.copyOf(sourceLogIds);
        }
    }

    private record Candidate(UUID sourceFindingId, UUID assetId) {
    }

    public Result preview(UUID authorizedTenant, String trustedIssuer, String raw,
            Collection<AssetBinding> trustedBindings) {
        ParsedBatch batch;
        try {
            batch = parser.parse(raw, authorizedTenant, trustedIssuer);
        } catch (SecurityException rejected) {
            return new Rejected(VERSION, Status.REJECTED, ErrorCode.SOURCE_NOT_AUTHORIZED);
        } catch (IllegalArgumentException rejected) {
            return new Rejected(VERSION, Status.REJECTED, ErrorCode.INVALID_FILE);
        }

        List<Finding> findings = matcher.match(batch, trustedBindings).stream()
                .map(row -> new Finding(row.source().sourceFindingId(), row.source().sourceLogIds(),
                        row.status(), row.assetId()))
                .toList();
        int accepted = 0;
        int skipped = 0;
        int conflicts = 0;
        Set<Candidate> candidates = new HashSet<>();
        for (Finding finding : findings) {
            switch (finding.status()) {
                case MATCHED -> {
                    accepted++;
                    candidates.add(new Candidate(finding.sourceFindingId(), finding.assetId()));
                }
                case UNMATCHED -> skipped++;
                case AMBIGUOUS -> conflicts++;
            }
        }
        return new Preview(VERSION, Status.READY_FOR_REVIEW, batch.sourceIssuer(), batch.exportId(),
                accepted, skipped, conflicts, candidates.size(), findings);
    }
}
