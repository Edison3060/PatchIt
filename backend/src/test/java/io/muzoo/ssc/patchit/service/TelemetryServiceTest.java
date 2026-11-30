package io.muzoo.ssc.patchit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class TelemetryServiceTest {
    @Test
    void rejectedRequestsKeepCountingAfterTheLogLimit(CapturedOutput output) {
        var time = new AtomicLong();
        var registry = new SimpleMeterRegistry();
        var telemetry = new TelemetryService(registry, time::get);
        UUID first = UUID.randomUUID();
        UUID threshold = UUID.randomUUID();
        telemetry.record(TelemetryService.Operation.DETAIL, 404, first);
        for (int request = 2; request < 20; request++) {
            telemetry.record(TelemetryService.Operation.DETAIL, 404, UUID.randomUUID());
        }
        telemetry.record(TelemetryService.Operation.DETAIL, 404, threshold);
        for (int request = 21; request <= 100; request++) {
            telemetry.record(TelemetryService.Operation.DETAIL, 404, UUID.randomUUID());
        }
        var counter = registry.get(TelemetryService.METRIC)
                .tags("operation", "detail", "result", "rejected").counter();
        assertEquals(100.0, counter.count());
        assertEquals(16, registry.getMeters().size());
        assertEquals(2, output.getAll().lines().filter(line -> line.contains("ticket_http")).count());
        assertTrue(output.getAll().contains("ticket_http operation=detail result=rejected trace=" + first));
        assertTrue(output.getAll()
                .contains("ticket_http_threshold operation=detail result=rejected trace=" + threshold));

        time.addAndGet(TimeUnit.MINUTES.toNanos(1));
        UUID next = UUID.randomUUID();
        telemetry.record(TelemetryService.Operation.DETAIL, 404, next);
        assertEquals(101.0, counter.count());
        assertEquals(3, output.getAll().lines().filter(line -> line.contains("ticket_http")).count());
        assertTrue(output.getAll().contains("ticket_http operation=detail result=rejected trace=" + next));
    }
}
