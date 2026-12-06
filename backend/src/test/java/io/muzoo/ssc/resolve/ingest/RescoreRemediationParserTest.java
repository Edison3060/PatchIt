package io.muzoo.ssc.resolve.ingest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RescoreRemediationParserTest {
    private static final UUID TENANT_ID = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID EXPORT_ID = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID FINDING_ID = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID LOG_ID = UUID.fromString("44444444-4444-4444-8444-444444444444");

    @Test
    void parsesRescoreRemediationV1WithCvss40AndNormalizesNoneSeverity() {
        String payload = """
                {
                  "schemaVersion": "rescore-remediation/1",
                  "sourceApp": "Rescore",
                  "producerNamespace": "research",
                  "tenantId": "%s",
                  "exportId": "%s",
                  "exportedAt": "2026-12-06T09:00:00.123Z",
                  "tasks": [
                    {
                      "sourceFindingId": "%s",
                      "sourceLogIds": ["%s"],
                      "assetRef": "api-gateway-01",
                      "cvssVersion": "4.0",
                      "cvssVector": "CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:N/SC:N/SI:N/SA:N",
                      "cvssNomenclature": "CVSS-B",
                      "cvssBaseScore": 9.3,
                      "cvssScore": 9.3,
                      "severity": "CRITICAL",
                      "priority": "P1",
                      "priorityRationale": "Exposed admin API",
                      "remediationGuidance": "Enforce RBAC middleware.",
                      "sourceEventAt": "2026-12-01T00:00:00Z",
                      "dueAt": "2026-12-08T00:00:00Z",
                      "policyVersion": "v1",
                      "timezone": "UTC"
                    },
                    {
                      "sourceFindingId": "55555555-5555-4555-8555-555555555555",
                      "sourceLogIds": ["%s"],
                      "assetRef": "docs-site/public",
                      "cvssVersion": "4.0",
                      "cvssVector": "CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:N/VI:N/VA:N/SC:N/SI:N/SA:N",
                      "cvssNomenclature": "CVSS-B",
                      "cvssBaseScore": 0.0,
                      "cvssScore": 0.0,
                      "severity": "NONE",
                      "priority": "P4",
                      "priorityRationale": "Informational",
                      "remediationGuidance": "No action required.",
                      "sourceEventAt": "2026-12-01T00:00:00.500Z",
                      "dueAt": "2027-01-01T00:00:00Z",
                      "policyVersion": "v1",
                      "timezone": "UTC"
                    }
                  ]
                }
                """.formatted(TENANT_ID, EXPORT_ID, FINDING_ID, LOG_ID, LOG_ID);

        TaskParser parser = new TaskParser();
        TaskParser.ParsedBatch batch = parser.parse(payload, TENANT_ID, "research");
        assertEquals("rescore-remediation/1", batch.schemaVersion());
        assertEquals(2, batch.tasks().size());
        assertEquals(new BigDecimal("9.3"), batch.tasks().get(0).cvssScore());
        assertEquals("CRITICAL", batch.tasks().get(0).severity());
        assertEquals("INFO", batch.tasks().get(1).severity());
        assertEquals("2026-12-01T00:00:00Z", batch.tasks().get(1).sourceEventAt());

        assertThrows(SecurityException.class, () -> parser.parse(payload, UUID.randomUUID(), "research"));
        assertThrows(SecurityException.class, () -> parser.parse(payload, TENANT_ID, "other-issuer"));
    }

    @Test
    void parsesRescoreRemediationV1WithGeneratedAtRootField() {
        String payload = """
                {
                  "schemaVersion": "rescore-remediation/1",
                  "sourceApp": "Rescore",
                  "producerNamespace": "rescore",
                  "tenantId": "%s",
                  "exportId": "%s",
                  "generatedAt": "2026-12-06T10:16:00Z",
                  "tasks": [
                    {
                      "sourceFindingId": "%s",
                      "sourceLogIds": ["%s"],
                      "assetRef": "api.acme-demo.internal",
                      "cvssVersion": "4.0",
                      "cvssVector": "CVSS:4.0/AV:N/AC:L/AT:N/PR:N/UI:N/VC:H/VI:H/VA:H/SC:N/SI:N/SA:N",
                      "cvssNomenclature": "CVSS-B",
                      "cvssBaseScore": 9.3,
                      "cvssScore": 9.3,
                      "severity": "CRITICAL",
                      "priority": "P1",
                      "priorityRationale": "Derived from CVSS v4.0 severity",
                      "remediationGuidance": "Use parameterized prepared statements.",
                      "sourceEventAt": "2026-12-06T10:15:00Z",
                      "dueAt": "2026-12-13T10:15:00Z",
                      "policyVersion": "v1",
                      "timezone": "UTC"
                    }
                  ]
                }
                """.formatted(TENANT_ID, EXPORT_ID, FINDING_ID, LOG_ID);

        TaskParser parser = new TaskParser();
        TaskParser.ParsedBatch batch = parser.parse(payload, TENANT_ID, "rescore");
        assertEquals("rescore-remediation/1", batch.schemaVersion());
        assertEquals(1, batch.tasks().size());
        assertEquals("api.acme-demo.internal", batch.tasks().get(0).assetRef());
    }
}
