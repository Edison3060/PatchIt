import io.muzoo.ssc.patchit.domain.ImportedFinding.MatchStatus;
import io.muzoo.ssc.patchit.ingest.TaskParser;
import io.muzoo.ssc.patchit.service.AssetMatchService;
import io.muzoo.ssc.patchit.service.AssetMatchService.AssetBinding;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public class AssetMatchSmoke {
    private static final UUID TENANT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID ASSET = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
    private static final String ISSUER = "judgeit.provisional";

    public static void main(String[] args) throws Exception {
        var parser = new TaskParser();
        var batch = parser.parse(Files.readString(Path.of(args[0])), TENANT, ISSUER);
        var service = new AssetMatchService();
        var binding = new AssetBinding(TENANT, ISSUER, "CMDB:asset-001", ASSET);
        var mapped = service.match(batch, List.of(binding, binding));

        check(mapped.size() == 2, "Both source tasks must be reviewable");
        check(mapped.get(0).status() == MatchStatus.MATCHED, "Known reference must match");
        check(ASSET.equals(mapped.get(0).assetId()), "Match must return exact durable asset");
        check(mapped.get(0).source().equals(batch.tasks().get(0)), "First task provenance must be unchanged");
        check(mapped.get(1).status() == MatchStatus.UNMATCHED, "Missing binding must be reviewable");
        check(mapped.get(1).assetId() == null, "Unmatched row must not get a placeholder asset");
        check(mapped.get(1).source().equals(batch.tasks().get(1)), "Unmatched task provenance must be unchanged");
        check(mapped.equals(service.match(batch, List.of(binding))), "Identical binding rows must deduplicate");
        System.out.println("AssetMatchSmoke: 8 checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
