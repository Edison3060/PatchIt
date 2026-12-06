package io.muzoo.ssc.patchit.web;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import io.muzoo.ssc.patchit.domain.AssetFindingLink;
import io.muzoo.ssc.patchit.ingest.TaskParser;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.TenantRole;
import io.muzoo.ssc.patchit.service.AssetFindingService;
import io.muzoo.ssc.patchit.service.TaskImportService;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/imports")
public final class ImportController {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final ActiveMembership memberships;
    private final TaskImportService imports;
    private final AssetFindingService assetFindings;
    private final JdbcTemplate jdbc;

    public ImportController(ActiveMembership memberships, TaskImportService imports,
            AssetFindingService assetFindings, JdbcTemplate jdbc) {
        this.memberships = memberships;
        this.imports = imports;
        this.assetFindings = assetFindings;
        this.jdbc = jdbc;
    }

    public record ImportBatchRow(UUID importBatchId, String sourceIssuer, UUID sourceExportId,
                                 String sourceSchemaVersion, int recordCount, String status, String receivedAt) {
    }

    public record StagedRecordRow(UUID importBatchId, String sourceIssuer, UUID sourceFindingId,
                                  String assetRef, String cvssVector, BigDecimal cvssScore,
                                  String severity, String dueAt, String sourcePolicyVersion,
                                  UUID linkedAssetId, String linkedAssetLabel, UUID ticketId, String ticketState) {
    }

    public record LinkRequest(UUID assetId, UUID sourceFindingId, String assetRef) {
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> list(Authentication authentication) {
        var actor = memberships.current(authentication);
        if (actor.role() != TenantRole.ADMINISTRATOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator role required.");
        }
        List<ImportBatchRow> batches = jdbc.query("""
                SELECT p.import_batch_id, p.source_issuer, p.source_export_id,
                       p.source_schema_version, p.record_count, p.status, p.received_at
                FROM patchit.source_import_payloads p
                WHERE p.tenant_id = ?
                ORDER BY p.received_at DESC, p.import_batch_id DESC
                LIMIT 100
                """, (rs, row) -> new ImportBatchRow(
                rs.getObject("import_batch_id", UUID.class),
                rs.getString("source_issuer"),
                rs.getObject("source_export_id", UUID.class),
                rs.getString("source_schema_version"),
                rs.getInt("record_count"),
                rs.getString("status"),
                utc(rs.getObject("received_at", OffsetDateTime.class))),
                actor.tenantId());

        List<StagedRecordRow> records = jdbc.query("""
                SELECT r.import_batch_id, r.source_issuer, r.source_finding_id, r.asset_ref,
                       r.cvss_vector, r.cvss_score, r.severity, r.due_at, r.source_policy_version,
                       l.asset_id AS linked_asset_id, a.display_label AS linked_asset_label,
                       t.ticket_id, t.state AS ticket_state
                FROM patchit.source_import_records r
                LEFT JOIN patchit.asset_finding_links l
                  ON l.tenant_id = r.tenant_id AND l.import_batch_id = r.import_batch_id
                 AND l.source_finding_id = r.source_finding_id AND l.asset_ref = r.asset_ref
                LEFT JOIN patchit.assets a
                  ON a.tenant_id = l.tenant_id AND a.asset_id = l.asset_id
                LEFT JOIN patchit.tickets t
                  ON t.tenant_id = r.tenant_id AND t.source_issuer = r.source_issuer
                 AND t.source_finding_id = r.source_finding_id
                 AND (l.asset_id IS NULL OR t.asset_id = l.asset_id)
                WHERE r.tenant_id = ?
                ORDER BY r.received_at DESC, r.source_finding_id ASC
                LIMIT 200
                """, (rs, row) -> new StagedRecordRow(
                rs.getObject("import_batch_id", UUID.class),
                rs.getString("source_issuer"),
                rs.getObject("source_finding_id", UUID.class),
                rs.getString("asset_ref"),
                rs.getString("cvss_vector"),
                rs.getBigDecimal("cvss_score"),
                rs.getString("severity"),
                utc(rs.getObject("due_at", OffsetDateTime.class)),
                rs.getString("source_policy_version"),
                rs.getObject("linked_asset_id", UUID.class),
                rs.getString("linked_asset_label"),
                rs.getObject("ticket_id", UUID.class),
                rs.getString("ticket_state")),
                actor.tenantId());

        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(Map.of("batches", batches, "records", records));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TaskImportService.ImportResult> upload(
            @RequestBody String rawJson, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (actor.role() != TenantRole.ADMINISTRATOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator role required.");
        }
        if (rawJson == null || rawJson.isBlank() || rawJson.length() > TaskParser.MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Import payload is empty or too large.");
        }
        JsonNode root;
        try {
            root = JSON.readTree(rawJson);
        } catch (Exception parseError) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON payload.");
        }
        if (!root.isObject()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Import payload must be a JSON object.");
        }
        String producerNamespace = root.path("producerNamespace").asText("");
        if (!producerNamespace.matches("[A-Za-z0-9._-]{1,120}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or missing producerNamespace.");
        }
        String effectiveJson = rawJson;
        String schemaVersion = root.path("schemaVersion").asText("");
        if (TaskParser.JUDGEIT_REMEDIATION_VERSION.equals(schemaVersion)
                && !actor.tenantId().toString().equals(root.path("tenantId").asText(""))) {
            ObjectNode rebound = ((ObjectNode) root).deepCopy();
            rebound.put("tenantId", actor.tenantId().toString());
            try {
                effectiveJson = JSON.writeValueAsString(rebound);
            } catch (Exception ignored) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to normalize import payload.");
            }
        }
        var result = imports.importValidatedInternal(actor.tenantId(), producerNamespace, effectiveJson);
        return ResponseEntity.status(result.replayed() ? HttpStatus.OK : HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(result);
    }

    @PostMapping(path = "/{importBatchId}/link", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AssetFindingLink> linkAsset(@PathVariable UUID importBatchId,
            @RequestBody LinkRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (body == null || body.assetId() == null || body.sourceFindingId() == null
                || body.assetRef() == null || body.assetRef().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "assetId, sourceFindingId, and assetRef are required.");
        }
        var link = assetFindings.associate(actor, body.assetId(),
                new AssetFindingLink.SourceRevision(importBatchId, body.sourceFindingId(), body.assetRef().trim()));
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(link);
    }

    private static String utc(OffsetDateTime value) {
        return value == null ? null : value.toInstant().toString();
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Invalid import request."));
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String, String>> conflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Import conflict."));
    }

    @ExceptionHandler(SecurityException.class)
    ResponseEntity<Map<String, String>> forbidden(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Access denied."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> statusError(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getReason() != null ? ex.getReason() : "Request failed."));
    }
}
