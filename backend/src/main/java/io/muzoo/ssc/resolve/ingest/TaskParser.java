package io.muzoo.ssc.resolve.ingest;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class TaskParser {
    public static final String VERSION = "resolve-rescore/0";
    public static final String SLA_VERSION = "resolve-rescore/1";
    public static final String RESCORE_REMEDIATION_VERSION = "rescore-remediation/1";
    public static final int MAX_BYTES = 1_000_000;
    private static final int MAX_SCORE_SCALE = 16_383;
    private static final String UUID_PATTERN = "[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}";
    private static final String VECTOR_PATTERN = "CVSS:3\\.1/AV:(N|A|L|P)/AC:(L|H)/PR:(N|L|H)/UI:(N|R)/S:(U|C)/C:(N|L|H)/I:(N|L|H)/A:(N|L|H)";
    private static final String VECTOR_40_PATTERN = "CVSS:4\\.0/AV:[NALP]/AC:[LH]/AT:[NP]/PR:[NLH]/UI:[NPA]/VC:[HLN]/VI:[HLN]/VA:[HLN]/SC:[HLN]/SI:[HLN]/SA:[HLN](?:/[A-Za-z0-9:._-]{1,40})*";
    private static final String UTC_PATTERN = "[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z";
    private static final String FLEX_UTC_PATTERN = "[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}(?:\\.[0-9]{1,9})?Z";
    private static final DateTimeFormatter UTC_FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss'Z'").withResolverStyle(ResolverStyle.STRICT);
    private static final Set<String> ROOT_FIELDS = Set.of("schemaVersion", "sourceApp", "producerNamespace", "tenantId", "exportId", "tasks");
    private static final Set<String> RESCORE_ROOT_FIELDS = Set.of("schemaVersion", "sourceApp", "producerNamespace", "tenantId", "exportId", "exportedAt", "tasks");
    private static final Set<String> RESCORE_GENERATED_ROOT_FIELDS = Set.of("schemaVersion", "sourceApp", "producerNamespace", "tenantId", "exportId", "generatedAt", "tasks");
    private static final Set<String> TASK_FIELDS = Set.of("sourceFindingId", "sourceLogIds", "assetRef", "cvssVector", "cvssScore", "severity", "dueAt");
    private static final Set<String> SLA_TASK_FIELDS = Set.of("sourceFindingId", "sourceLogIds", "assetRef",
            "cvssVector", "cvssScore", "severity", "dueAt", "policyVersion", "sourceEventAt");
    private static final Set<String> RESCORE_TASK_FIELDS = Set.of("sourceFindingId", "sourceLogIds", "assetRef",
            "cvssVersion", "cvssVector", "cvssNomenclature", "cvssBaseScore", "cvssScore", "severity",
            "priority", "priorityRationale", "remediationGuidance", "sourceEventAt", "dueAt", "policyVersion", "timezone");
    private static final Set<String> SEVERITIES = Set.of("CRITICAL", "HIGH", "MEDIUM", "LOW", "INFO");
    private static final Set<String> RESCORE_SEVERITIES = Set.of("CRITICAL", "HIGH", "MEDIUM", "LOW", "INFO", "NONE");

    public record SourceTask(UUID sourceFindingId, List<UUID> sourceLogIds, String assetRef,
            String cvssVector, BigDecimal cvssScore, String severity, String dueAt, String recordSha256,
            String policyVersion, String sourceEventAt) {
        public SourceTask {
            sourceLogIds = List.copyOf(sourceLogIds);
        }
    }

    public record ParsedBatch(UUID tenantId, String sourceIssuer, UUID exportId, String schemaVersion,
            List<SourceTask> tasks, String payloadSha256, String rawPayload) {
        public ParsedBatch {
            tasks = List.copyOf(tasks);
        }
    }

    public ParsedBatch parse(String raw, UUID authorizedTenantId, String trustedIssuer) {
        if (authorizedTenantId == null || trustedIssuer == null
                || !trustedIssuer.matches("[A-Za-z0-9._-]{1,120}")) {
            throw new SecurityException("Trusted import context required");
        }
        if (raw == null || raw.isEmpty() || raw.length() > MAX_BYTES
                || raw.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new IllegalArgumentException("Invalid import payload size");
        }
        Object decoded = new Decoder(raw).parse();
        if (!(decoded instanceof Map<?, ?> rawMap)) {
            throw new IllegalArgumentException("Unexpected JSON object shape");
        }
        Object version = rawMap.get("schemaVersion");
        boolean isRescoreRemediation = RESCORE_REMEDIATION_VERSION.equals(version);
        boolean includesSla = SLA_VERSION.equals(version) || isRescoreRemediation;
        Set<String> expectedRootFields = isRescoreRemediation
                ? (rawMap.containsKey("generatedAt") ? RESCORE_GENERATED_ROOT_FIELDS : RESCORE_ROOT_FIELDS)
                : ROOT_FIELDS;
        Map<String, Object> root = object(decoded, expectedRootFields);
        if ((!VERSION.equals(version) && !SLA_VERSION.equals(version) && !isRescoreRemediation)
                || !"Rescore".equals(root.get("sourceApp"))) {
            throw new IllegalArgumentException("Unsupported import contract");
        }
        if (isRescoreRemediation) {
            utcFlexible(root.containsKey("generatedAt") ? root.get("generatedAt") : root.get("exportedAt"));
        }
        if (!trustedIssuer.equals(root.get("producerNamespace"))) {
            throw new SecurityException("Untrusted import issuer");
        }
        UUID tenantId = uuid(root.get("tenantId"));
        if (!authorizedTenantId.equals(tenantId)) {
            throw new SecurityException("Import tenant does not match authorized context");
        }
        UUID exportId = uuid(root.get("exportId"));
        List<Object> values = array(root.get("tasks"), 1000);
        if (values.isEmpty()) {
            throw new IllegalArgumentException("Empty import batch");
        }
        List<SourceTask> tasks = new ArrayList<>();
        Set<String> identities = new HashSet<>();
        Set<String> expectedTaskFields = isRescoreRemediation
                ? RESCORE_TASK_FIELDS
                : (includesSla ? SLA_TASK_FIELDS : TASK_FIELDS);
        for (Object item : values) {
            Map<String, Object> row = object(item, expectedTaskFields);
            UUID findingId = uuid(row.get("sourceFindingId"));
            List<Object> sourceIds = array(row.get("sourceLogIds"), 100);
            List<UUID> logs = new ArrayList<>();
            for (Object id : sourceIds) logs.add(uuid(id));
            if (new HashSet<>(logs).size() != logs.size()) {
                throw new IllegalArgumentException("Duplicate source log identifier");
            }
            String assetRef = string(row.get("assetRef"),
                    isRescoreRemediation ? "[A-Za-z0-9._:/-]{1,120}" : "[A-Za-z0-9._:-]{1,120}");
            String vector = isRescoreRemediation
                    ? cvssVectorAny(row.get("cvssVector"))
                    : string(row.get("cvssVector"), VECTOR_PATTERN);
            if (!(row.get("cvssScore") instanceof BigDecimal score)
                    || score.scale() < -MAX_SCORE_SCALE || score.scale() > MAX_SCORE_SCALE
                    || score.compareTo(BigDecimal.ZERO) < 0 || score.compareTo(BigDecimal.TEN) > 0) {
                throw new IllegalArgumentException("Invalid upstream CVSS score");
            }
            String rawSeverity = string(row.get("severity"), "[A-Z]{3,8}");
            if (!(isRescoreRemediation ? RESCORE_SEVERITIES : SEVERITIES).contains(rawSeverity)) {
                throw new IllegalArgumentException("Invalid upstream severity");
            }
            String severity = "NONE".equals(rawSeverity) ? "INFO" : rawSeverity;
            String dueAt = row.get("dueAt") == null ? null
                    : (isRescoreRemediation ? utcFlexible(row.get("dueAt")) : utc(row.get("dueAt"), includesSla));
            String policyVersion = includesSla ? string(row.get("policyVersion"), "[A-Za-z0-9._/-]{1,80}") : null;
            String sourceEventAt = includesSla
                    ? (isRescoreRemediation ? utcFlexible(row.get("sourceEventAt")) : utc(row.get("sourceEventAt"), true))
                    : null;
            if (!identities.add(findingId + "|" + assetRef)) {
                throw new IllegalArgumentException("Duplicate source finding asset reference");
            }
            String resolvedVersion = isRescoreRemediation
                    ? RESCORE_REMEDIATION_VERSION
                    : (includesSla ? SLA_VERSION : VERSION);
            String canonical = findingId + "|" + assetRef + "|" + vector + "|"
                    + score.stripTrailingZeros().toPlainString() + "|" + severity + "|"
                    + (dueAt == null ? "NULL" : dueAt) + "|" + logs;
            if (includesSla) {
                canonical += "|" + resolvedVersion + "|" + policyVersion + "|" + sourceEventAt;
            }
            tasks.add(new SourceTask(findingId, logs, assetRef, vector, score, severity, dueAt,
                    sha256(canonical), policyVersion, sourceEventAt));
        }
        String resolvedSchema = isRescoreRemediation
                ? RESCORE_REMEDIATION_VERSION
                : (includesSla ? SLA_VERSION : VERSION);
        return new ParsedBatch(tenantId, trustedIssuer, exportId, resolvedSchema, tasks, sha256(raw), raw);
    }

    private static String cvssVectorAny(Object input) {
        if (!(input instanceof String value)
                || value.length() > 256
                || (!value.matches(VECTOR_40_PATTERN) && !value.matches(VECTOR_PATTERN))) {
            throw new IllegalArgumentException("Invalid JSON string field");
        }
        return value;
    }

    private static String utc(Object input, boolean requiresPositiveYear) {
        String value = string(input, UTC_PATTERN);
        try {
            if (LocalDateTime.parse(value, UTC_FORMAT).getYear() == 0 && requiresPositiveYear) {
                throw new IllegalArgumentException("Invalid UTC SLA timestamp");
            }
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Invalid UTC SLA timestamp");
        }
        return value;
    }

    private static String utcFlexible(Object input) {
        String value = string(input, FLEX_UTC_PATTERN);
        try {
            var instant = java.time.Instant.parse(value);
            var ldt = LocalDateTime.ofInstant(instant, java.time.ZoneOffset.UTC);
            if (ldt.getYear() <= 0) {
                throw new IllegalArgumentException("Invalid UTC SLA timestamp");
            }
            return ldt.truncatedTo(java.time.temporal.ChronoUnit.SECONDS).format(UTC_FORMAT);
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException("Invalid UTC SLA timestamp");
        }
    }

    public static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static Map<String, Object> object(Object input, Set<String> fields) {
        if (!(input instanceof Map<?, ?> map) || !map.keySet().equals(fields)) {
            throw new IllegalArgumentException("Unexpected JSON object shape");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        map.forEach((key, value) -> result.put((String) key, value));
        return result;
    }

    private static List<Object> array(Object input, int max) {
        if (!(input instanceof List<?> items) || items.size() > max) {
            throw new IllegalArgumentException("Invalid JSON array");
        }
        return new ArrayList<>(items);
    }

    private static String string(Object input, String pattern) {
        if (!(input instanceof String value) || !value.matches(pattern)) {
            throw new IllegalArgumentException("Invalid JSON string field");
        }
        return value;
    }

    private static UUID uuid(Object input) {
        return UUID.fromString(string(input, UUID_PATTERN));
    }

    private static final class Decoder {
        private final String input;
        private int index;

        private Decoder(String input) {
            this.input = input;
        }

        Object parse() {
            Object result = value(0);
            whitespace();
            if (index != input.length()) throw new IllegalArgumentException("Trailing JSON input");
            return result;
        }

        private Object value(int depth) {
            if (depth > 16) throw new IllegalArgumentException("JSON depth exceeds limit");
            whitespace();
            char next = peek();
            if (next == '{') return objectValue(depth + 1);
            if (next == '[') return arrayValue(depth + 1);
            if (next == '"') return text();
            if (next == '-' || next >= '0' && next <= '9') return number();
            if (consume("true")) return Boolean.TRUE;
            if (consume("false")) return Boolean.FALSE;
            if (consume("null")) return null;
            throw new IllegalArgumentException("Invalid JSON value");
        }

        private Map<String, Object> objectValue(int depth) {
            expect('{');
            Map<String, Object> result = new LinkedHashMap<>();
            whitespace();
            if (take('}')) return result;
            do {
                whitespace();
                String key = text();
                whitespace();
                expect(':');
                Object item = value(depth);
                if (result.containsKey(key)) {
                    throw new IllegalArgumentException("Duplicate JSON key");
                }
                result.put(key, item);
                whitespace();
                if (take('}')) return result;
                expect(',');
            } while (true);
        }

        private List<Object> arrayValue(int depth) {
            expect('[');
            List<Object> result = new ArrayList<>();
            whitespace();
            if (take(']')) return result;
            do {
                if (result.size() >= 1000) throw new IllegalArgumentException("JSON array exceeds limit");
                result.add(value(depth));
                whitespace();
                if (take(']')) return result;
                expect(',');
            } while (true);
        }

        private String text() {
            expect('"');
            StringBuilder result = new StringBuilder();
            while (index < input.length()) {
                char item = input.charAt(index++);
                if (item == '"') {
                    String value = result.toString();
                    for (int offset = 0; offset < value.length(); offset++) {
                        if (Character.isHighSurrogate(value.charAt(offset))) {
                            if (++offset >= value.length() || !Character.isLowSurrogate(value.charAt(offset))) {
                                throw new IllegalArgumentException("Unpaired JSON surrogate");
                            }
                        } else if (Character.isLowSurrogate(value.charAt(offset))) {
                            throw new IllegalArgumentException("Unpaired JSON surrogate");
                        }
                    }
                    return value;
                }
                if (item < 0x20) throw new IllegalArgumentException("Unescaped JSON control");
                if (item == '\\') {
                    if (index >= input.length()) throw new IllegalArgumentException("Invalid JSON escape");
                    char escaped = input.charAt(index++);
                    switch (escaped) {
                        case '"' -> result.append('"');
                        case '\\' -> result.append('\\');
                        case '/' -> result.append('/');
                        case 'b' -> result.append('\b');
                        case 'f' -> result.append('\f');
                        case 'n' -> result.append('\n');
                        case 'r' -> result.append('\r');
                        case 't' -> result.append('\t');
                        case 'u' -> {
                            if (index + 4 > input.length()) throw new IllegalArgumentException("Invalid unicode escape");
                            try {
                                result.append((char) Integer.parseInt(input.substring(index, index + 4), 16));
                            } catch (NumberFormatException exception) {
                                throw new IllegalArgumentException("Invalid unicode escape", exception);
                            }
                            index += 4;
                        }
                        default -> throw new IllegalArgumentException("Invalid JSON escape");
                    }
                } else {
                    result.append(item);
                }
                if (result.length() > 4096) throw new IllegalArgumentException("JSON string exceeds limit");
            }
            throw new IllegalArgumentException("Unclosed JSON string");
        }

        private BigDecimal number() {
            int start = index;
            take('-');
            if (!take('0')) digits();
            if (take('.')) digits();
            if (take('e') || take('E')) {
                if (!take('+')) take('-');
                digits();
            }
            if (index - start > 32) throw new IllegalArgumentException("JSON number exceeds limit");
            try {
                return new BigDecimal(input.substring(start, index));
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid JSON number", exception);
            }
        }

        private void digits() {
            int before = index;
            while (index < input.length() && input.charAt(index) >= '0' && input.charAt(index) <= '9') index++;
            if (before == index) throw new IllegalArgumentException("Expected JSON digit");
        }

        private void whitespace() {
            while (index < input.length() && " \t\r\n".indexOf(input.charAt(index)) >= 0) index++;
        }

        private boolean consume(String value) {
            if (input.startsWith(value, index)) {
                index += value.length();
                return true;
            }
            return false;
        }

        private char peek() {
            if (index == input.length()) throw new IllegalArgumentException("Unexpected end of JSON");
            return input.charAt(index);
        }

        private boolean take(char value) {
            if (index < input.length() && input.charAt(index) == value) {
                index++;
                return true;
            }
            return false;
        }

        private void expect(char value) {
            whitespace();
            if (!take(value)) throw new IllegalArgumentException("Invalid JSON delimiter");
        }
    }
}
