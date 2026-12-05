package io.muzoo.ssc.patchit.web;

import io.muzoo.ssc.patchit.security.ActiveMembership;
import io.muzoo.ssc.patchit.security.TenantRole;
import io.muzoo.ssc.patchit.service.PostureExportService;
import io.muzoo.ssc.patchit.service.PosturePopulation;
import java.time.DateTimeException;
import java.time.YearMonth;
import java.time.ZoneOffset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public final class PostureExportController {
    private static final Logger LOG = LoggerFactory.getLogger(PostureExportController.class);
    private final ActiveMembership memberships;
    private final PostureExportService exports;
    private final boolean enabled;

    public PostureExportController(ActiveMembership memberships, PostureExportService exports,
            @Value("${patchit.posture-export.enabled:false}") boolean enabled) {
        this.memberships = memberships;
        this.exports = exports;
        this.enabled = enabled;
    }

    @GetMapping(value = "/api/posture/export", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> download(Authentication authentication,
            @RequestParam(name = "month", defaultValue = "") String month) {
        if (!enabled) {
            return ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build();
        }
        var actor = memberships.current(authentication);
        if (actor.role() != TenantRole.ADMINISTRATOR) {
            throw new SecurityException("Resource unavailable");
        }
        if (!month.matches("[0-9]{4}-[0-9]{2}")) {
            throw new IllegalArgumentException("Invalid posture month");
        }
        YearMonth selection = YearMonth.parse(month);
        var start = selection.atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        var end = selection.plusMonths(1).atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        byte[] body = exports.export(actor, new PosturePopulation.Window(start, end));
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON)
                .cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("posture-metrics.json").build().toString())
                .body(body);
    }

    @ExceptionHandler({DateTimeException.class, IllegalArgumentException.class})
    ResponseEntity<Void> invalid() {
        LOG.debug("POSTURE_EXPORT_INVALID_MONTH");
        return ResponseEntity.badRequest().cacheControl(CacheControl.noStore()).build();
    }

    @ExceptionHandler({ResponseStatusException.class, SecurityException.class})
    ResponseEntity<Void> unavailable() {
        LOG.debug("POSTURE_EXPORT_SCOPE_UNAVAILABLE");
        return ResponseEntity.status(HttpStatus.NOT_FOUND).cacheControl(CacheControl.noStore()).build();
    }
}
