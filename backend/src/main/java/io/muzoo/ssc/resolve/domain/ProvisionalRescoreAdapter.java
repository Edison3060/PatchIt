package io.muzoo.ssc.resolve.domain;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class ProvisionalRescoreAdapter {
    public static final String VERSION = "resolve-provisional/0";
    private final String expectedNamespace;

    public ProvisionalRescoreAdapter(String expectedNamespace) {
        if (expectedNamespace == null || !expectedNamespace.matches("[A-Za-z0-9._-]{1,120}")) {
            throw new IllegalArgumentException("Invalid configured source namespace");
        }
        this.expectedNamespace = expectedNamespace;
    }

    public RemediationCore.Batch read(String json) {
        if (json == null || json.length() > 1_000_000) {
            throw new IllegalArgumentException("Offline JSON size is invalid");
        }
        Object decoded = new Decoder(json).parse();
        Map<String, Object> root = object(decoded, Set.of("contractVersion", "sourceApp", "tenantId", "exportId", "tasks"));
        if (!VERSION.equals(string(root.get("contractVersion")))) {
            throw new IllegalArgumentException("Unsupported provisional contract version");
        }
        UUID tenantId = uuid(root.get("tenantId"));
        UUID exportId = uuid(root.get("exportId"));
        List<Object> records = array(root.get("tasks"), 1000);
        List<RemediationCore.Task> tasks = new ArrayList<>();
        for (Object record : records) {
            Map<String, Object> task = object(record, Set.of("producerNamespace", "sourceFindingId", "sourceLogIds", "severity", "cvssScore", "assetIds"));
            String namespace = string(task.get("producerNamespace"));
            if (!expectedNamespace.equals(namespace)) {
                throw new SecurityException("Source namespace is not trusted for this importer");
            }
            UUID findingId = uuid(task.get("sourceFindingId"));
            List<UUID> sourceLogs = uuids(task.get("sourceLogIds"), 100);
            String severity = string(task.get("severity"));
            Object rawScore = task.get("cvssScore");
            if (!(rawScore instanceof BigDecimal score)) {
                throw new IllegalArgumentException("Expected numeric source score");
            }
            List<UUID> assetIds = uuids(task.get("assetIds"), 100);
            tasks.add(new RemediationCore.Task(new RemediationCore.Finding(tenantId, namespace, findingId, sourceLogs, severity, score), assetIds));
        }
        return new RemediationCore.Batch(tenantId, exportId, string(root.get("sourceApp")), tasks);
    }

    private static Map<String, Object> object(Object value, Set<String> expected) {
        if (!(value instanceof Map<?, ?> raw) || !raw.keySet().equals(expected)) {
            throw new IllegalArgumentException("Missing, extra or invalid JSON object fields");
        }
        Map<String, Object> object = new LinkedHashMap<>();
        raw.forEach((k, v) -> object.put((String) k, v));
        return object;
    }

    private static List<Object> array(Object value, int max) {
        if (!(value instanceof List<?> list) || list.size() > max) {
            throw new IllegalArgumentException("Invalid JSON array");
        }
        return new ArrayList<>(list);
    }

    private static List<UUID> uuids(Object value, int max) {
        return array(value, max).stream().map(ProvisionalRescoreAdapter::uuid).toList();
    }

    private static UUID uuid(Object value) {
        try {
            String id = string(value);
            if (!id.matches("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")) {
                throw new IllegalArgumentException("Malformed UUID");
            }
            return UUID.fromString(id);
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("Invalid UUID field", exception);
        }
    }

    private static String string(Object value) {
        if (!(value instanceof String result)) {
            throw new IllegalArgumentException("Expected JSON string");
        }
        return result;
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
            if (index != input.length()) {
                throw new IllegalArgumentException("Trailing JSON input");
            }
            return result;
        }

        private Object value(int depth) {
            if (depth > 16) {
                throw new IllegalArgumentException("JSON nesting too deep");
            }
            whitespace();
            char current = peek();
            if (current == '{') return objectValue(depth + 1);
            if (current == '[') return arrayValue(depth + 1);
            if (current == '"') return text();
            if (current == '-' || current >= '0' && current <= '9') return number();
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
                    throw new IllegalArgumentException("Duplicate JSON object key");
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
            StringBuilder builder = new StringBuilder();
            while (index < input.length()) {
                char character = input.charAt(index++);
                if (character == '"') {
                    String result = builder.toString();
                    for (int i = 0; i < result.length(); i++) {
                        char item = result.charAt(i);
                        if (Character.isHighSurrogate(item)) {
                            if (i + 1 >= result.length() || !Character.isLowSurrogate(result.charAt(++i))) {
                                throw new IllegalArgumentException("Unpaired JSON surrogate");
                            }
                        } else if (Character.isLowSurrogate(item)) {
                            throw new IllegalArgumentException("Unpaired JSON surrogate");
                        }
                    }
                    return result;
                }
                if (character < 0x20) throw new IllegalArgumentException("Unescaped JSON control character");
                if (character == '\\') {
                    if (index >= input.length()) throw new IllegalArgumentException("Invalid JSON escape");
                    char escaped = input.charAt(index++);
                    switch (escaped) {
                        case '"' -> builder.append('"');
                        case '\\' -> builder.append('\\');
                        case '/' -> builder.append('/');
                        case 'b' -> builder.append('\b');
                        case 'f' -> builder.append('\f');
                        case 'n' -> builder.append('\n');
                        case 'r' -> builder.append('\r');
                        case 't' -> builder.append('\t');
                        case 'u' -> {
                            if (index + 4 > input.length()) throw new IllegalArgumentException("Invalid unicode escape");
                            try {
                                builder.append((char) Integer.parseInt(input.substring(index, index + 4), 16));
                            } catch (NumberFormatException exception) {
                                throw new IllegalArgumentException("Invalid unicode escape", exception);
                            }
                            index += 4;
                        }
                        default -> throw new IllegalArgumentException("Invalid JSON escape");
                    }
                } else {
                    builder.append(character);
                }
            }
            throw new IllegalArgumentException("Unclosed JSON string");
        }

        private BigDecimal number() {
            int start = index;
            take('-');
            if (!take('0')) {
                digits(true);
            }
            if (take('.')) digits(true);
            if (take('e') || take('E')) {
                if (!take('+')) take('-');
                digits(true);
            }
            if (index - start > 32) throw new IllegalArgumentException("JSON number exceeds limit");
            try {
                return new BigDecimal(input.substring(start, index));
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Invalid JSON number", exception);
            }
        }

        private void digits(boolean required) {
            int before = index;
            while (index < input.length() && input.charAt(index) >= '0' && input.charAt(index) <= '9') index++;
            if (required && before == index) throw new IllegalArgumentException("Expected JSON digit");
        }

        private void whitespace() {
            while (index < input.length() && " \t\r\n".indexOf(input.charAt(index)) >= 0) index++;
        }

        private boolean consume(String expected) {
            if (input.startsWith(expected, index)) {
                index += expected.length();
                return true;
            }
            return false;
        }

        private char peek() {
            if (index >= input.length()) throw new IllegalArgumentException("Unexpected end of JSON");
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
