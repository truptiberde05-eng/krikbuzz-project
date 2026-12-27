package com.krikbuzz.service;

import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Which matches currently have a running simulator. */
@Component
public class SimulationFlags {
    private final Set<String> running = ConcurrentHashMap.newKeySet();

    public void set(String matchId, boolean on) {
        if (on) running.add(matchId);
        else running.remove(matchId);
    }

    public boolean isRunning(String matchId) { return running.contains(matchId); }
}
