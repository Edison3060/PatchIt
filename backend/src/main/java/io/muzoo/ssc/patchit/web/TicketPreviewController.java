package io.muzoo.ssc.patchit.web;

import io.muzoo.ssc.patchit.domain.Ticket.State;
import io.muzoo.ssc.patchit.repository.TicketPreviewRepository;
import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.service.TicketWorkflowService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/tickets")
public final class TicketPreviewController {
    private static final Logger LOG = LoggerFactory.getLogger(TicketPreviewController.class);
    private final TicketPreviewRepository previews;
    private final TicketWorkflowService workflow;
    private final ActiveMembership memberships;
    private final boolean enabled;

    public TicketPreviewController(TicketPreviewRepository previews, TicketWorkflowService workflow,
            ActiveMembership memberships, @Value("${patchit.ticket-preview.enabled:false}") boolean enabled) {
        this.previews = previews;
        this.workflow = workflow;
        this.memberships = memberships;
        this.enabled = enabled;
    }

    private void requireEnabled() {
        if (!enabled) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<Void> requestFailure(ResponseStatusException failure) {
        return ResponseEntity.status(failure.getStatusCode()).cacheControl(CacheControl.noStore()).build();
    }

    @ExceptionHandler({MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    ResponseEntity<Void> invalidParameter() {
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping("/board")
    public ResponseEntity<TicketPreviewRepository.BoardSnapshot> board(Authentication authentication) {
        requireEnabled();
        var actor = memberships.current(authentication);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(previews.board(actor, workflow.allowsAssignedWork(actor)));
    }

    @GetMapping("/{ticketId}/detail")
    public ResponseEntity<TicketPreviewRepository.DetailSnapshot> detail(@PathVariable UUID ticketId,
            @RequestParam(required = false) UUID before, Authentication authentication) {
        requireEnabled();
        try {
            var actor = memberships.current(authentication);
            var detail = previews.detail(actor, ticketId, before)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(detail);
        } catch (ResponseStatusException failure) {
            LOG.debug("Ticket detail denied: status {}", failure.getStatusCode().value());
            throw failure;
        }
    }

    @PostMapping(path = "/{ticketId}/start", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> start(@PathVariable UUID ticketId, @RequestParam String contractVersion,
            @RequestParam UUID requestId, @RequestParam String expectedRevision, Authentication authentication) {
        requireEnabled();
        var actor = memberships.current(authentication);
        TicketWorkflowService.TransitionCommand command;
        try {
            if (!"patchit-ticket-start/0".equals(contractVersion) || !expectedRevision.matches("[0-9]{1,16}")) {
                throw new IllegalArgumentException();
            }
            command = new TicketWorkflowService.TransitionCommand(TicketWorkflowService.COMMAND_VERSION,
                    requestId, Long.parseLong(expectedRevision), State.TRIAGE, State.IN_PROGRESS);
        } catch (IllegalArgumentException invalid) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        }
        try {
            workflow.transition(actor, ticketId, command);
        } catch (SecurityException unavailable) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }
}
