package io.muzoo.ssc.patchit.domain;

import io.muzoo.ssc.patchit.ingest.TaskParser.SourceTask;
import java.util.Objects;
import java.util.UUID;

public record ImportedFinding(SourceTask source, MatchStatus status, UUID assetId) {
    public enum MatchStatus {
        MATCHED, UNMATCHED, AMBIGUOUS
    }

    public ImportedFinding {
        Objects.requireNonNull(source);
        Objects.requireNonNull(status);
        if ((status == MatchStatus.MATCHED) != (assetId != null)) {
            throw new IllegalArgumentException("A matched finding requires exactly one asset");
        }
    }
}
