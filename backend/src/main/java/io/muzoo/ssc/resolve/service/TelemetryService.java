package io.muzoo.ssc.resolve.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public final class TelemetryService {
    public static final String TRACE_HEADER = "X-Resolve-Trace";
    public static final String METRIC = "resolve.ticket.http.requests";
    private static final Logger LOG = LoggerFactory.getLogger(TelemetryService.class);

    public enum Operation {
        BOARD("board"), SEARCH("search"), DETAIL("detail"), START("start");

        private final String tag;

        Operation(String tag) {
            this.tag = tag;
        }
    }

    private enum Result {
        COMPLETE("complete", 0), REJECTED("rejected", 20), THROTTLED("throttled", 20),
        ERROR("error", 5);

        private final String tag;
        private final int threshold;

        Result(String tag, int threshold) {
            this.tag = tag;
            this.threshold = threshold;
        }

        static Result forStatus(int status) {
            if (status >= 500) return ERROR;
            if (status == 429) return THROTTLED;
            if (status >= 400) return REJECTED;
            return COMPLETE;
        }
    }

    private static final class Sample {
        private final Counter counter;
        private long minute = Long.MIN_VALUE;
        private int count;

        Sample(Counter counter) {
            this.counter = counter;
        }

        synchronized int record(long now, int sampleLimit) {
            counter.increment();
            if (now > minute) {
                minute = now;
                count = 0;
            }
            if (now < minute || count >= sampleLimit) return -1;
            return ++count;
        }
    }

    private final Map<Operation, Map<Result, Sample>> samples = new EnumMap<>(Operation.class);
    private final LongSupplier nanoTime;

    @Autowired
    public TelemetryService(MeterRegistry meters) {
        this(meters, System::nanoTime);
    }

    TelemetryService(MeterRegistry meters, LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
        for (Operation operation : Operation.values()) {
            var results = new EnumMap<Result, Sample>(Result.class);
            for (Result result : Result.values()) {
                results.put(result, new Sample(meters.counter(METRIC, "operation", operation.tag,
                        "result", result.tag)));
            }
            samples.put(operation, results);
        }
    }

    public void record(Operation operation, int status, UUID trace) {
        Result result = Result.forStatus(status);
        long minute = Math.floorDiv(nanoTime.getAsLong(), TimeUnit.MINUTES.toNanos(1));
        int count = samples.get(operation).get(result).record(minute, Math.max(1, result.threshold));
        if (count == 1) {
            LOG.info("ticket_http operation={} result={} trace={}", operation.tag, result.tag, trace);
        }
        if (count == result.threshold) {
            LOG.warn("ticket_http_threshold operation={} result={} trace={}", operation.tag, result.tag, trace);
        }
    }
}
