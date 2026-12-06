import io.muzoo.ssc.resolve.domain.ImportedFinding.MatchStatus;
import io.muzoo.ssc.resolve.service.AssetMatchService.AssetBinding;
import io.muzoo.ssc.resolve.service.ImportPreviewService;
import io.muzoo.ssc.resolve.service.ImportPreviewService.ErrorCode;
import io.muzoo.ssc.resolve.service.ImportPreviewService.Finding;
import io.muzoo.ssc.resolve.service.ImportPreviewService.Preview;
import io.muzoo.ssc.resolve.service.ImportPreviewService.Rejected;
import io.muzoo.ssc.resolve.service.ImportPreviewService.Status;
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
    private static final String ISSUER = "rescore.provisional";

    public static void main(String[] args) throws Exception {
        String raw = Files.readString(Path.of(args[0]));
        var service = new ImportPreviewService();
        var first = new AssetBinding(TENANT, ISSUER, "CMDB:asset-001", ASSET);
        var second = new AssetBinding(TENANT, ISSUER, "CMDB:asset-002", ASSET);
        var expected = new Preview("resolve-import-preview/0", Status.READY_FOR_REVIEW, ISSUER, EXPORT,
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
        var malformed = new Rejected("resolve-import-preview/0", Status.REJECTED, ErrorCode.INVALID_FILE);
        String invalidSecondTask = raw.replace("CMDB:asset-002", "<private-evidence>");
        check(malformed.equals(service.preview(TENANT, ISSUER, invalidSecondTask, null)),
                "A bad second record must fail before bindings are consulted");
        check(malformed.equals(service.preview(TENANT, ISSUER, raw.replace("4.0", "1e-2147483647"), null)),
                "A tiny score exponent must be rejected before decimal expansion");
        check(malformed.equals(service.preview(TENANT, ISSUER, raw.replace("4.0", "0e2147483647"), null)),
                "An oversized zero exponent must be rejected");
        check(malformed.equals(service.preview(TENANT, ISSUER, raw.replace("4.0", "1e-16384"), null)),
                "Scores beyond journal fractional capacity must be rejected");
        check(service.preview(TENANT, ISSUER, raw.replace("4.0", "1e-16383"), List.of(first)) instanceof Preview,
                "Scores at journal fractional capacity must remain representable");
        check(malformed.equals(service.preview(TENANT, ISSUER, raw.replace("resolve-rescore/0", "unknown"), null)),
                "Unsupported input versions must be rejected");
        UUID foreignTenant = UUID.fromString("77777777-7777-4777-8777-777777777777");
        var unauthorized = new Rejected("resolve-import-preview/0", Status.REJECTED, ErrorCode.SOURCE_NOT_AUTHORIZED);
        check(unauthorized.equals(service.preview(foreignTenant, ISSUER, raw, null)),
                "Wrong tenant must fail without raw source identifiers or binding reads");
        check(unauthorized.equals(service.preview(TENANT, "untrusted.issuer", raw, null)),
                "Wrong issuer must return the same redacted response");
        check(expected.equals(service.preview(TENANT, ISSUER, raw, List.of(first))),
                "Rejected attempts must not change a subsequent valid preview");
        System.out.println("ImportPreviewSmoke: 16 checks passed");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
