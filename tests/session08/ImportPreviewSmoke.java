import io.muzoo.ssc.patchit.domain.ImportedFinding.MatchStatus;
import io.muzoo.ssc.patchit.service.AssetMatchService.AssetBinding;
import io.muzoo.ssc.patchit.service.ImportPreviewService;
import io.muzoo.ssc.patchit.service.ImportPreviewService.Finding;
import io.muzoo.ssc.patchit.service.ImportPreviewService.Preview;
import io.muzoo.ssc.patchit.service.ImportPreviewService.Status;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

public class ImportPreviewSmoke {
    private static final UUID TENANT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID EXPORT = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID FIRST = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID SECOND = UUID.fromString("44444444-4444-4444-8444-444444444444");
    private static final UUID LOG = UUID.fromString("55555555-5555-4555-8555-555555555555");
    private static final UUID ASSET = UUID.fromString("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa");
    private static final UUID OTHER_ASSET = UUID.fromString("bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb");
    private static final String ISSUER = "judgeit.provisional";

    public static void main(String[] args) throws Exception {
        String raw = Files.readString(Path.of(args[0]));
        var service = new ImportPreviewService();
        var first = new AssetBinding(TENANT, ISSUER, "CMDB:asset-001", ASSET);
        var second = new AssetBinding(TENANT, ISSUER, "CMDB:asset-002", ASSET);
        var expected = new Preview("patchit-import-preview/0", Status.READY_FOR_REVIEW, ISSUER, EXPORT,
                1, 1, 0, 1, List.of(new Finding(FIRST, List.of(LOG), MatchStatus.MATCHED, ASSET),
                        new Finding(SECOND, List.of(), MatchStatus.UNMATCHED, null)));

        check(expected.equals(service.preview(TENANT, ISSUER, raw, List.of(first))),
                "Preview must match all expected counts and provenance fields");
        check(expected.equals(service.preview(TENANT, ISSUER, raw, List.of(first, first))),
                "Repeated binding must preserve the exact preview");
        var duplicateCandidate = (Preview) service.preview(TENANT, ISSUER,
                raw.replace(SECOND.toString(), FIRST.toString()), List.of(first, second));
        check(duplicateCandidate.accepted() == 2, "Both source rows must remain reviewable");
        check(duplicateCandidate.ticketCandidateCount() == 1, "One finding and asset imply one candidate");
        var alternate = new AssetBinding(TENANT, ISSUER, "CMDB:asset-002", OTHER_ASSET);
        var twoAssets = (Preview) service.preview(TENANT, ISSUER,
                raw.replace(SECOND.toString(), FIRST.toString()), List.of(first, alternate));
        check(twoAssets.ticketCandidateCount() == 2, "One finding mapped to two assets implies two candidates");
        var conflict = (Preview) service.preview(TENANT, ISSUER, raw, List.of(first, second, alternate));
        check(conflict.accepted() == 1 && conflict.conflicts() == 1 && conflict.skipped() == 0,
                "Ambiguous binding must count as a conflict without making a ticket candidate");
        check(conflict.findings().get(1).equals(new Finding(SECOND, List.of(), MatchStatus.AMBIGUOUS, null)),
                "Conflict row must keep provenance and redact candidate UUIDs");
        System.out.println("ImportPreviewSmoke: 7 checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
