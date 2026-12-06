package io.muzoo.ssc.patchit.web;

import io.muzoo.ssc.patchit.domain.Asset;
import io.muzoo.ssc.patchit.domain.AssetOwnership;
import io.muzoo.ssc.patchit.domain.AssetRetirement;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.TenantRole;
import io.muzoo.ssc.patchit.service.AssetIdentityService;
import io.muzoo.ssc.patchit.service.AssetLifecycleService;
import io.muzoo.ssc.patchit.service.AssetService;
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
@RequestMapping("/api/assets")
public final class AssetManagementController {
    private final ActiveMembership memberships;
    private final AssetIdentityService assetIdentity;
    private final AssetService assetService;
    private final AssetLifecycleService lifecycle;
    private final JdbcTemplate jdbc;

    public AssetManagementController(ActiveMembership memberships, AssetIdentityService assetIdentity,
            AssetService assetService, AssetLifecycleService lifecycle, JdbcTemplate jdbc) {
        this.memberships = memberships;
        this.assetIdentity = assetIdentity;
        this.assetService = assetService;
        this.lifecycle = lifecycle;
        this.jdbc = jdbc;
    }

    public record TeamRow(UUID teamId, String teamName) {
    }

    public record CreateAssetRequest(String externalKey, String displayLabel, String environment,
                                     UUID ownerTeamId, String classification) {
    }

    public record AddAliasRequest(String alias) {
    }

    public record RetireAssetRequest(String reason) {
    }

    @GetMapping(path = "/teams", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<TeamRow>> listTeams(Authentication authentication) {
        var actor = memberships.current(authentication);
        List<TeamRow> teams = jdbc.query("""
                SELECT team_id, COALESCE(team_name, 'Default Team') AS team_name
                FROM patchit.asset_owner_teams
                WHERE tenant_id = ?
                ORDER BY team_id ASC
                """, (rs, row) -> new TeamRow(rs.getObject("team_id", UUID.class), rs.getString("team_name")),
                actor.tenantId());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(teams);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Asset> create(@RequestBody CreateAssetRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (actor.role() != TenantRole.ADMINISTRATOR) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Administrator role required.");
        }
        if (body == null || body.externalKey() == null || body.displayLabel() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "externalKey and displayLabel are required.");
        }
        String env = (body.environment() == null || body.environment().isBlank())
                ? "PROD" : body.environment().trim().toUpperCase(java.util.Locale.ROOT);
        Asset created = assetIdentity.create(actor, body.externalKey().trim(), body.displayLabel().trim(), env);

        UUID teamId = body.ownerTeamId();
        if (teamId == null) {
            var defaultTeams = jdbc.query(
                    "SELECT team_id FROM patchit.asset_owner_teams WHERE tenant_id = ? ORDER BY team_id LIMIT 1",
                    (rs, row) -> rs.getObject("team_id", UUID.class), actor.tenantId());
            if (!defaultTeams.isEmpty()) {
                teamId = defaultTeams.get(0);
            }
        }
        if (teamId != null) {
            AssetOwnership.Classification classification = AssetOwnership.Classification.INTERNAL;
            if (body.classification() != null && !body.classification().isBlank()) {
                classification = AssetOwnership.Classification.valueOf(
                        body.classification().trim().toUpperCase(java.util.Locale.ROOT));
            }
            assetService.transferOwnership(actor, created.assetId(), teamId,
                    classification, AssetOwnership.Status.ACTIVE);
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(created);
    }

    @PostMapping(path = "/{assetId}/aliases", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Asset> addAlias(@PathVariable UUID assetId,
            @RequestBody AddAliasRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (body == null || body.alias() == null || body.alias().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "alias is required.");
        }
        Asset updated = assetIdentity.addAlias(actor, assetId, body.alias().trim());
        return ResponseEntity.status(HttpStatus.CREATED)
                .cacheControl(CacheControl.noStore())
                .body(updated);
    }

    @PostMapping(path = "/{assetId}/retire", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<AssetRetirement> retire(@PathVariable UUID assetId,
            @RequestBody RetireAssetRequest body, Authentication authentication) {
        var actor = memberships.current(authentication);
        if (body == null || body.reason() == null || body.reason().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reason is required.");
        }
        AssetRetirement retirement = lifecycle.retire(actor, assetId, body.reason().trim());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(retirement);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Invalid asset request."));
    }

    @ExceptionHandler(IllegalStateException.class)
    ResponseEntity<Map<String, String>> conflict(IllegalStateException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Asset conflict."));
    }

    @ExceptionHandler(SecurityException.class)
    ResponseEntity<Map<String, String>> denied(SecurityException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getMessage() != null ? ex.getMessage() : "Access denied."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Map<String, String>> statusError(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode()).cacheControl(CacheControl.noStore())
                .body(Map.of("error", ex.getReason() != null ? ex.getReason() : "Request failed."));
    }
}
