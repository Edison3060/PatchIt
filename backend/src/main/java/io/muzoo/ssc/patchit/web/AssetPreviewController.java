package io.muzoo.ssc.patchit.web;

import io.muzoo.ssc.patchit.domain.Ticket.State;
import io.muzoo.ssc.patchit.repository.AssetPreviewRepository;
import io.muzoo.ssc.patchit.repository.InventoryQuery;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/assets")
public final class AssetPreviewController {
    private static final Logger LOG = LoggerFactory.getLogger(AssetPreviewController.class);
    private final AssetPreviewRepository previews;
    private final ActiveMembership memberships;
    private final boolean enabled;

    public AssetPreviewController(AssetPreviewRepository previews, ActiveMembership memberships,
            @Value("${patchit.asset-preview.enabled:false}") boolean enabled) {
        this.previews = previews;
        this.memberships = memberships;
        this.enabled = enabled;
    }

    @GetMapping("/inventory")
    public ResponseEntity<AssetPreviewRepository.AssetPage> inventory(Authentication authentication,
            @RequestParam(required = false) String q, @RequestParam(required = false) UUID team,
            @RequestParam(required = false) State state, @RequestParam(required = false) InventoryQuery.Order order,
            @RequestParam(required = false) String cursor) {
        requireEnabled();
        var actor = memberships.current(authentication);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(previews.inventory(actor, new InventoryQuery(q, team, state, order, cursor)));
    }

    @GetMapping("/{assetId}/inventory-detail")
    public ResponseEntity<AssetPreviewRepository.AssetDetail> detail(
            @PathVariable UUID assetId, Authentication authentication) {
        requireEnabled();
        var row = previews.detail(memberships.current(authentication), assetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(row);
    }

    private void requireEnabled() {
        if (!enabled) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Void> unavailable(ResponseStatusException failure) {
        LOG.debug("Asset preview unavailable: status {}", failure.getStatusCode().value());
        return ResponseEntity.status(failure.getStatusCode()).cacheControl(CacheControl.noStore()).build();
    }

    @ExceptionHandler(SecurityException.class)
    ResponseEntity<Void> denied() {
        return unavailable(new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, IllegalArgumentException.class})
    ResponseEntity<Void> invalid() {
        return unavailable(new ResponseStatusException(HttpStatus.BAD_REQUEST));
    }

    @ExceptionHandler(InventoryQuery.StaleCursor.class)
    ResponseEntity<Void> stale() {
        return unavailable(new ResponseStatusException(HttpStatus.CONFLICT));
    }
}
