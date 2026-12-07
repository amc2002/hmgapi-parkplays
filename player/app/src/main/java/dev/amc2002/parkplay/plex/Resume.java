package dev.amc2002.parkplay.plex;

/** Where to start a title: the saved position, unless it was never started or is within the last minute. */
public final class Resume {
    private Resume() {}

    public static long startMs(long viewOffsetMs, long durationMs) {
        if (viewOffsetMs <= 0 || durationMs <= 0 || viewOffsetMs > durationMs - 60_000) return 0;
        return viewOffsetMs;
    }
}
