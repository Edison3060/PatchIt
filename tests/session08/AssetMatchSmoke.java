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
        String raw = batch.rawPayload();
        var discovery = parser.parse(raw.replace("CMDB:asset-001", "shared.example.test")
                .replace("CMDB:asset-002", "192.0.2.19"), TENANT, ISSUER);
        UUID foreignTenant = UUID.fromString("77777777-7777-4777-8777-777777777777");
        UUID otherAsset = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");
        var foreignBindings = List.of(
                new AssetBinding(foreignTenant, ISSUER, "shared.example.test", ASSET),
                new AssetBinding(foreignTenant, ISSUER, "shared.example.test", otherAsset),
                new AssetBinding(TENANT, "another.issuer", "192.0.2.19", ASSET),
                new AssetBinding(foreignTenant, ISSUER, "192.0.2.19", otherAsset));
        var unresolved = service.match(discovery, foreignBindings);
        check(unresolved.stream().allMatch(row -> row.status() == MatchStatus.UNMATCHED
                && row.assetId() == null), "Shared labels and foreign bindings must never resolve");
        check(unresolved.equals(service.match(discovery, List.of())), "Foreign data must not affect results");
        var ambiguous = service.match(batch, List.of(binding,
                new AssetBinding(TENANT, ISSUER, binding.assetRef(), otherAsset)));
        check(ambiguous.get(0).status() == MatchStatus.AMBIGUOUS, "Conflicting explicit assignments need review");
        check(ambiguous.get(0).assetId() == null, "Ambiguity must not disclose a candidate");
        check(ambiguous.get(0).source().equals(batch.tasks().get(0)), "Ambiguity must preserve source");
        var mixed = service.match(batch, List.of(binding,
                new AssetBinding(foreignTenant, ISSUER, binding.assetRef(), otherAsset)));
        check(mapped.equals(mixed), "Foreign rows must not make a known match ambiguous");
        var uuidReference = parser.parse(raw.replace("CMDB:asset-001", ASSET.toString()), TENANT, ISSUER);
        check(service.match(uuidReference, List.of(binding)).get(0).status() == MatchStatus.UNMATCHED,
                "A UUID-shaped reference must not be treated as a direct asset ID");
        check(service.match(batch, List.of(new AssetBinding(TENANT, ISSUER, "cmdb:asset-001", ASSET)))
                        .get(0).status() == MatchStatus.UNMATCHED,
                "Opaque references must not be normalized");
        System.out.println("AssetMatchSmoke: 16 checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
