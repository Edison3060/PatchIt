import io.muzoo.ssc.patchit.ingest.TaskParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

public final class TaskParserSmoke {
    private static int checks;
    private static final UUID TENANT = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final TaskParser PARSER = new TaskParser();
    private static final String ISSUER = "judgeit.provisional";

    private static void require(boolean value) {
        checks++;
        if (!value) throw new AssertionError("Check " + checks + " failed");
    }

    private static void reject(String text) {
        checks++;
        try {
            PARSER.parse(text, TENANT, ISSUER);
            throw new AssertionError("Expected reject on check " + checks);
        } catch (IllegalArgumentException | SecurityException expected) {
        }
    }

    public static void main(String[] args) throws Exception {
        String source = Files.readString(Path.of(args[0]));
        TaskParser.ParsedBatch batch = PARSER.parse(source, TENANT, ISSUER);
        require(batch.tasks().size() == 2);
        require(batch.tenantId().equals(TENANT));
        require(batch.sourceIssuer().equals(ISSUER));
        require(batch.exportId().equals(UUID.fromString("22222222-2222-4222-8222-222222222222")));
        require(batch.payloadSha256().equals(TaskParser.sha256(source)));
        require(batch.rawPayload().equals(source));
        require(batch.tasks().get(0).sourceLogIds().size() == 1);
        require(batch.tasks().get(0).dueAt().equals("2026-12-01T00:00:00Z"));
        require(batch.tasks().get(1).dueAt() == null);
        require(batch.tasks().get(0).recordSha256().length() == 64);
        try { batch.tasks().clear(); throw new AssertionError("Mutable list"); }
        catch (UnsupportedOperationException expected) { checks++; }
        try { batch.tasks().get(0).sourceLogIds().clear(); throw new AssertionError("Mutable list"); }
        catch (UnsupportedOperationException expected) { checks++; }
        String source2 = source.replace("9.8", "9.80");
        require(PARSER.parse(source2, TENANT, ISSUER).tasks().get(0).recordSha256().equals(batch.tasks().get(0).recordSha256()));
        require(!PARSER.parse(source2, TENANT, ISSUER).payloadSha256().equals(batch.payloadSha256()));
        reject(source.replace("patchit-judgeit/0", "patchit-judgeit/1"));
        reject(source.replace("CVSS:3.1/AV:N", "CVSS:3.1/AV:X"));
        reject(source.replace("2026-12-01T00:00:00Z", "2026-12-01T00:00:00+00:00"));
        reject(source.replace("2026-12-01T00:00:00Z", "2026-02-30T00:00:00Z"));
        reject(source.replace("9.8", "11.0"));
        reject(source.replace("11111111-1111-4111-8111-111111111111", "99999999-9999-4999-8999-999999999999"));
        reject(source.replace("judgeit.provisional", "evil.producer"));
        reject(source.replace("CMDB:asset-001", "10.0.0.1|bad"));
        reject(source.replace("\"sourceLogIds\": [\"55555555-5555-4555-8555-555555555555\"]", "\"sourceLogIds\": [\"55555555-5555-4555-8555-555555555555\", \"55555555-5555-4555-8555-555555555555\"]"));
        reject(source.replace("\"dueAt\": null", "\"dueAt\": null, \"dueAt\": null"));
        reject(source.replace("\"dueAt\": null", "\"dueAt\": null, \"extra\": 1"));
        reject(source.replace("\"cvssScore\": 9.8", "\"cvssScore\": \"9.8\""));
        reject(source.replace("\"tasks\": [", "\"tasks\": [], \"other\": ["));
        reject(source.replace("\"tasks\": [", "\"tasks\": [\n" + source.substring(source.indexOf("{\n      \"sourceFindingId\""), source.indexOf("    },\n    {\n")) + "},\n"));
        reject(source.replace("\"dueAt\": null", "\"dueAt\": \"\uD800\""));
        reject("{".repeat(19) + "0" + "}".repeat(19));
        reject(source + " trailing");
        reject(source.repeat(1500));
        checks++;
        try { PARSER.parse(source, null, ISSUER); throw new AssertionError(); }
        catch (SecurityException expected) { }
        checks++;
        try { PARSER.parse(source, TENANT, null); throw new AssertionError(); }
        catch (SecurityException expected) { }
        System.out.println("TaskParserSmoke: " + checks + " assertions PASS");
    }
}
