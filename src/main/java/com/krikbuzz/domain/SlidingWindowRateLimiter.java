package com.krikbuzz.domain;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/** Allows at most {@code max} actions per key in any rolling time window. Thread safe. */
public class SlidingWindowRateLimiter {
    private final int max;
    private final long windowMillis;
    private final LongSupplier clock;
    private final Map<String, Deque<Long>> hits = new ConcurrentHashMap<>();

    public SlidingWindowRateLimiter(int max, long windowMillis, LongSupplier clock) {
        this.max = max;
        this.windowMillis = windowMillis;
        this.clock = clock;
    }

    public boolean tryAcquire(String key) {
        Deque<Long> queue = hits.computeIfAbsent(key, k -> new ArrayDeque<>());
        synchronized (queue) {
            long now = clock.getAsLong();
            while (!queue.isEmpty() && now - queue.peekFirst() >= windowMillis) queue.pollFirst();
            if (queue.size() >= max) return false;
            queue.addLast(now);
            return true;
        }
    }
}
