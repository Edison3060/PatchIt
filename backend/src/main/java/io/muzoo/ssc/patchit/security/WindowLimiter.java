package io.muzoo.ssc.patchit.security;

import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;

public final class WindowLimiter {
    private record Window(long startedAt, int count) {
    }

    private final int maximum;
    private final long windowNanos;
    private final int maximumKeys;
    private final LongSupplier clock;
    private final Map<String, Window> windows = new HashMap<>();

    public WindowLimiter(int maximum, long windowNanos, int maximumKeys, LongSupplier clock) {
        if (maximum < 1 || windowNanos < 1 || maximumKeys < 1 || clock == null) {
            throw new IllegalArgumentException("Invalid rate policy");
        }
        this.maximum = maximum;
        this.windowNanos = windowNanos;
        this.maximumKeys = maximumKeys;
        this.clock = clock;
    }

    public synchronized boolean allow(String remoteAddress) {
        String key = remoteAddress == null || remoteAddress.isBlank() ? "unknown" : remoteAddress;
        long now = clock.getAsLong();
        Window existing = windows.get(key);
        if (existing != null) {
            long elapsed = now - existing.startedAt();
            if (elapsed >= 0 && elapsed < windowNanos) {
                if (existing.count() >= maximum) {
                    return false;
                }
                windows.put(key, new Window(existing.startedAt(), existing.count() + 1));
                return true;
            }
        }
        if (windows.size() >= maximumKeys && !windows.containsKey(key)) {
            windows.entrySet().removeIf(entry -> {
                long elapsed = now - entry.getValue().startedAt();
                return elapsed < 0 || elapsed >= windowNanos;
            });
            if (windows.size() >= maximumKeys) {
                return false;
            }
        }
        windows.put(key, new Window(now, 1));
        return true;
    }
}
