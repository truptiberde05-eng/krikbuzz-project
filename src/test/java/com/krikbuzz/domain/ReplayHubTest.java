package com.krikbuzz.domain;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.*;

class ReplayHubTest {

    private final List<ReplayHub.Event> log = new CopyOnWriteArrayList<>();

    private ReplayHub hub(ExecutorService pool) {
        return new ReplayHub((t, since) -> log.stream().filter(e -> e.seq() > since).toList(), pool);
    }

    private void append(long seq) { log.add(new ReplayHub.Event(seq, Long.toString(seq))); }

    @Test
    void replaysMissedEventsThenContinuesLive() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(4);
        ReplayHub hub = hub(pool);
        LongStream.rangeClosed(1, 10).forEach(this::append);
        List<String> got = new CopyOnWriteArrayList<>();
        hub.subscribe("demo", 4, "hello", got::add);
        append(11);
        hub.publish("demo");
        hub.publish("demo");
        pool.shutdown();
        assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        assertEquals(List.of("hello", "5", "6", "7", "8", "9", "10", "11"), got);
    }

    @Test
    void fiftySubscribersJoiningDuringPublishingGetEveryEventOnceInOrder() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(8);
        ExecutorService joiners = Executors.newFixedThreadPool(8);
        ReplayHub hub = hub(pool);
        List<List<String>> inboxes = new ArrayList<>();
        CountDownLatch joined = new CountDownLatch(50);
        for (int i = 0; i < 50; i++) {
            List<String> inbox = new CopyOnWriteArrayList<>();
            inboxes.add(inbox);
            joiners.execute(() -> { hub.subscribe("demo", 0, null, inbox::add); joined.countDown(); });
        }
        for (long seq = 1; seq <= 500; seq++) { append(seq); hub.publish("demo"); }
        assertTrue(joined.await(10, TimeUnit.SECONDS));
        hub.publish("demo");
        joiners.shutdown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(30, TimeUnit.SECONDS));
        List<String> expected = LongStream.rangeClosed(1, 500).mapToObj(Long::toString).toList();
        inboxes.forEach(inbox -> assertEquals(expected, inbox));
    }

    @Test
    void brokenConnectionIsDroppedWithoutAffectingOthers() {
        ReplayHub hub = new ReplayHub((t, s) -> List.of(), Runnable::run);
        hub.subscribe("demo", 0, "hi", p -> { throw new IllegalStateException("closed"); });
        List<String> got = new ArrayList<>();
        hub.subscribe("demo", 0, null, got::add);
        hub.broadcast("demo", "chat");
        assertEquals(1, hub.subscriberCount());
        assertEquals(List.of("chat"), got);
    }
}
