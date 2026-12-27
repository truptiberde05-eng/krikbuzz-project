package com.krikbuzz.service;

import com.krikbuzz.entity.Ball;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class SimulatorServiceTest {
    private final ScoringService scoring = mock(ScoringService.class);
    private final SimulationFlags flags = new SimulationFlags();
    private final SimulatorService simulator = new SimulatorService(scoring, flags, 500);

    @AfterEach
    void stop() { simulator.shutdown(); }

    @Test
    void demoStartsANewRoundWhenTheMatchIsOver() {
        when(scoring.bowl(eq("demo"), any())).thenReturn(Optional.empty(), Optional.of(mock(Ball.class)));
        simulator.start("demo", 500);
        verify(scoring, timeout(3000)).nextRound("demo");
        assertTrue(flags.isRunning("demo"));
    }

    @Test
    void anotherMatchStopsWhenItIsOver() throws InterruptedException {
        when(scoring.bowl(eq("final"), any())).thenReturn(Optional.empty());
        simulator.start("final", 500);
        Thread.sleep(1600);
        assertFalse(flags.isRunning("final"));
        verify(scoring, never()).nextRound("final");
        verify(scoring, times(1)).bowl(eq("final"), any());
    }

    @Test
    void startingTwiceKeepsOneSimulator() throws InterruptedException {
        when(scoring.bowl(eq("demo"), any())).thenReturn(Optional.of(mock(Ball.class)));
        simulator.start("demo", 500);
        simulator.start("demo", 500);
        Thread.sleep(1300);
        simulator.stop("demo");
        verify(scoring, atMost(2)).bowl(eq("demo"), any());
        assertFalse(flags.isRunning("demo"));
    }
}
