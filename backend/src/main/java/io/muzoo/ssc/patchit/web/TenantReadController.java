package io.muzoo.ssc.patchit.web;

import io.muzoo.ssc.patchit.repository.TenantScopedRepository;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
public final class TenantReadController {
    private final TenantScopedRepository repository;
    private final ActiveMembership memberships;

    public TenantReadController(TenantScopedRepository repository, ActiveMembership memberships) {
        this.repository = repository;
        this.memberships = memberships;
    }

    @GetMapping("/assets/{assetId}")
    public ResponseEntity<TenantScopedRepository.AssetRow> asset(
            @PathVariable UUID assetId, Authentication authentication) {
        var actor = memberships.current(authentication);
        var row = repository.asset(actor, assetId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(row);
    }

    @GetMapping("/tickets/{ticketId}")
    public ResponseEntity<TenantScopedRepository.TicketRow> ticket(
            @PathVariable UUID ticketId, Authentication authentication) {
        var actor = memberships.current(authentication);
        var row = repository.ticket(actor, ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        return ResponseEntity.ok().header("Cache-Control", "no-store").body(row);
    }
}
