package dev.amc2002.parkplay.play;

/** Progress reports to Plex at most every 10 seconds while playing. */
public final class ReportClock {
    static final long EVERY_MS = 10_000;
    private long last = Long.MIN_VALUE;

    public synchronized boolean due(long nowMs) {
        if (last != Long.MIN_VALUE && nowMs - last < EVERY_MS) return false;
        last = nowMs;
        return true;
    }
}
