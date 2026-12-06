import io.muzoo.ssc.result.ingest.ResolveMetricsParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

class ResultParserProbe {
    public static void main(String[] args) throws Exception {
        var parser = new ResolveMetricsParser();
        UUID local = UUID.fromString("10000000-0000-4000-8000-000000000020");
        var control = parser.parse(Files.readAllBytes(Path.of(args[0])), local, "tenant-a");
        if (!"synthetic-q1".equals(control.snapshot().snapshotId())) {
            throw new AssertionError("Result synthetic control did not round-trip");
        }
        try {
            parser.parse(Files.readAllBytes(Path.of(args[1])), local, local.toString());
        } catch (IllegalArgumentException rejected) {
            if (!"INVALID_FIELDS".equals(rejected.getMessage())) throw rejected;
            System.out.println("Result parser: synthetic control accepted and Resolve draft rejected (INVALID_FIELDS)");
            return;
        }
        throw new AssertionError("Result parser accepted the Resolve draft");
    }
}
