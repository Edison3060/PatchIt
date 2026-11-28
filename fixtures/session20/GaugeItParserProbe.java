import io.muzoo.ssc.gaugeit.ingest.PatchItMetricsParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

class GaugeItParserProbe {
    public static void main(String[] args) throws Exception {
        var parser = new PatchItMetricsParser();
        UUID local = UUID.fromString("10000000-0000-4000-8000-000000000020");
        var control = parser.parse(Files.readAllBytes(Path.of(args[0])), local, "tenant-a");
        if (!"synthetic-q1".equals(control.snapshot().snapshotId())) {
            throw new AssertionError("GaugeIt synthetic control did not round-trip");
        }
        try {
            parser.parse(Files.readAllBytes(Path.of(args[1])), local, local.toString());
        } catch (IllegalArgumentException rejected) {
            if (!"INVALID_FIELDS".equals(rejected.getMessage())) throw rejected;
            System.out.println("GaugeIt parser: synthetic control accepted and PatchIt draft rejected (INVALID_FIELDS)");
            return;
        }
        throw new AssertionError("GaugeIt parser accepted the PatchIt draft");
    }
}
