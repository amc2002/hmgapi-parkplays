package dev.amc2002.parkplay.play;

/**
 * Numbers each stream the player starts. A scheduled retry carries its stream's number and runs only if that stream
 * is still the current one, so a retry cannot restart a stream the server ended or override a newer seek.
 */
public final class StreamGen {
    private int current;
    private boolean stopped;

    /** A new stream starts: its number. */
    public synchronized int next() {
        current++;
        stopped = false;
        return current;
    }

    /** Playback was stopped on purpose (server ended it, gave up, leaving): nothing pending may restart it. */
    public synchronized void stop() { stopped = true; }

    public synchronized boolean isCurrent(int gen) { return !stopped && gen == current; }
}
