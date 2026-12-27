package com.krikbuzz.domain;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;

/**
 * Delivers sequenced events to subscribers without gaps or duplicates.
 *
 * Replay and live delivery use the same code: each subscriber remembers the last sequence number it
 * was sent (its cursor) and is always sent "everything after the cursor", read from the stored log.
 * A publish is only a signal that the log has grown, so it can never be lost or arrive out of order.
 */
public class ReplayHub {

    /** A stored event with its sequence number. */
    public record Event(long seq, String payload) { }

    /** Where messages go, for example a WebSocket session. */
    public interface Sink {
        void send(String payload) throws Exception;
    }

    public static final class Subscriber {
        private final String topic;
        private final Sink sink;
        private long cursor;
        private boolean closed;

        private Subscriber(String topic, long since, Sink sink) {
            this.topic = topic;
            this.cursor = since;
            this.sink = sink;
        }
    }

    private final BiFunction<String, Long, List<Event>> log;
    private final Executor executor;
    private final Set<Subscriber> subscribers = ConcurrentHashMap.newKeySet();

    public ReplayHub(BiFunction<String, Long, List<Event>> log, Executor executor) {
        this.log = log;
        this.executor = executor;
    }

    /** Sends the greeting, then every event after {@code since}, then keeps the subscriber live. */
    public Subscriber subscribe(String topic, long since, String greeting, Sink sink) {
        Subscriber s = new Subscriber(topic, since, sink);
        synchronized (s) {
            // Holding the lock keeps live messages behind the greeting.
            subscribers.add(s);
            if (greeting != null) send(s, greeting);
            drain(s);
        }
        return s;
    }

    public void unsubscribe(Subscriber s) {
        if (s == null) return;
        subscribers.remove(s);
        synchronized (s) { s.closed = true; }
    }

    /** Call after new events were committed to the log. */
    public void publish(String topic) {
        forEach(topic, this::drain);
    }

    /** Sends a message that has no sequence number (chat, commentary, score summary). */
    public void broadcast(String topic, String payload) {
        forEach(topic, s -> send(s, payload));
    }

    public int subscriberCount() { return subscribers.size(); }

    private void forEach(String topic, java.util.function.Consumer<Subscriber> action) {
        for (Subscriber s : subscribers) {
            if (!s.topic.equals(topic)) continue;
            executor.execute(() -> {
                synchronized (s) { action.accept(s); }
            });
        }
    }

    private void drain(Subscriber s) {
        if (s.closed) return;
        for (Event e : log.apply(s.topic, s.cursor)) {
            if (e.seq() <= s.cursor) continue;
            if (!send(s, e.payload())) return;
            s.cursor = e.seq();
        }
    }

    private boolean send(Subscriber s, String payload) {
        if (s.closed) return false;
        try {
            s.sink.send(payload);
            return true;
        } catch (Exception ex) {
            // Drop a broken connection; the client reconnects and replays from its own last sequence.
            s.closed = true;
            subscribers.remove(s);
            return false;
        }
    }
}
