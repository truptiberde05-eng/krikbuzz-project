package com.krikbuzz.service;

import com.krikbuzz.domain.DeliveryGenerator;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Map;
import java.util.concurrent.*;

/** Generates demo deliveries on a timer (always less than 3 seconds apart). */
@Service
public class SimulatorService {
    private static final Logger log = LoggerFactory.getLogger(SimulatorService.class);
    private final ScoringService scoring;
    private final SimulationFlags flags;
    private final int defaultInterval;
    private final DeliveryGenerator generator = new DeliveryGenerator(new SecureRandom());
    private final ScheduledExecutorService timer = Executors.newScheduledThreadPool(2);
    private final Map<String, ScheduledFuture<?>> jobs = new ConcurrentHashMap<>();

    public SimulatorService(ScoringService scoring, SimulationFlags flags,
                            @Value("${app.simulator.interval-ms:2000}") int interval) {
        this.scoring = scoring;
        this.flags = flags;
        this.defaultInterval = Math.max(500, Math.min(2900, interval));
    }

    public synchronized void start(String matchId, Integer intervalMs) {
        stop(matchId);
        int interval = intervalMs == null ? defaultInterval : intervalMs;
        flags.set(matchId, true);
        jobs.put(matchId, timer.scheduleWithFixedDelay(() -> tick(matchId), interval, interval, TimeUnit.MILLISECONDS));
    }

    public synchronized void stop(String matchId) {
        flags.set(matchId, false);
        ScheduledFuture<?> job = jobs.remove(matchId);
        if (job != null) job.cancel(false);
    }

    public boolean step(String matchId) {
        return scoring.bowl(matchId, generator::next).isPresent();
    }

    private void tick(String matchId) {
        try {
            if (step(matchId)) return;
            if (!matchId.equals("demo")) {
                stop(matchId);
                return;
            }
            // The demo never ends: start the next round and bowl straight away.
            scoring.nextRound(matchId);
            step(matchId);
        } catch (RuntimeException e) {
            // Keep the timer alive after a temporary problem such as a database restart.
            log.error("Simulator tick failed for {}", matchId, e);
        }
    }

    @PreDestroy
    void shutdown() { timer.shutdownNow(); }
}
