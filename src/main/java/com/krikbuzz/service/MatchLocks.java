package com.krikbuzz.service;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * One lock per match, so a delivery and a prediction can never be processed at the same moment.
 * This works for a single server, which is how this project runs.
 */
@Component
public class MatchLocks {
    private final Map<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    public <T> T withLock(String matchId, Supplier<T> work) {
        ReentrantLock lock = locks.computeIfAbsent(matchId, k -> new ReentrantLock());
        lock.lock();
        try {
            return work.get();
        } finally {
            lock.unlock();
        }
    }
}
