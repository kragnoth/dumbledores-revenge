package jaffa.core;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/** One end of a two-way message pipe. Single player uses {@link #pair}; a network version can implement the same interface. */
public interface Link<IN, OUT> {
    void send(OUT message);
    /** Next message, or null when there is none waiting. */
    IN poll();

    record Pair(Link<ToClient, ToServer> client, Link<ToServer, ToClient> server) {}

    static Pair pair() {
        Queue<ToServer> up = new ConcurrentLinkedQueue<>();
        Queue<ToClient> down = new ConcurrentLinkedQueue<>();
        return new Pair(new Local<>(down, up), new Local<>(up, down));
    }

    record Local<IN, OUT>(Queue<IN> in, Queue<OUT> out) implements Link<IN, OUT> {
        @Override public void send(OUT m) { out.add(m); }
        @Override public IN poll() { return in.poll(); }
    }
}
