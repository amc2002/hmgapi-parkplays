package dev.amc2002.parkplay.play;

/**
 * What to do when the stream fails: retry network trouble and server (5xx) errors until the current outage has
 * lasted 3 minutes, however fast the failures come (a phone hotspot can drop for a minute); give up at once on a 4xx
 * (the server refused this stream). An outage ends when playback runs again ({@link #onPlaying()}).
 */
public final class RetryPolicy {
    public enum Decision { RETRY, GIVE_UP_TERMINAL, GIVE_UP_EXHAUSTED }

    static final long OUTAGE_MS = 3 * 60 * 1000L;
    private static final long[] DELAYS_MS = {3000, 6000, 10000};

    private long outageStart = -1;
    private int retries;
    private boolean serverError;

    /** @param httpStatusOrMinus1 the HTTP status of a bad response, or -1 for a network/IO error. */
    public synchronized Decision onError(int httpStatusOrMinus1, long nowMs) {
        serverError = httpStatusOrMinus1 >= 500;
        if (httpStatusOrMinus1 >= 400 && httpStatusOrMinus1 < 500) return Decision.GIVE_UP_TERMINAL;
        if (outageStart < 0) outageStart = nowMs;
        if (nowMs - outageStart > OUTAGE_MS) return Decision.GIVE_UP_EXHAUSTED;
        retries++;
        return Decision.RETRY;
    }

    /**
     * True for Media3's IO error codes (PlaybackException.ERROR_CODE_IO_*, 2000-2999 in Media3 1.4.1): the network
     * or the server. Decoder, parser and other errors will not get better by retrying.
     */
    public static boolean isNetworkCode(int media3ErrorCode) {
        return media3ErrorCode >= 2000 && media3ErrorCode < 3000;
    }

    /** Wait before the next retry: 3 s, 6 s, then 10 s for every later retry of this outage. */
    public synchronized long nextDelayMs() {
        int i = Math.max(0, Math.min(retries, DELAYS_MS.length) - 1);
        return DELAYS_MS[i];
    }

    /** True when the last error was a 5xx (the server had a problem, not the hotspot). */
    public synchronized boolean lastWasServerError() {
        return serverError;
    }

    /** Playback is running again: the outage is over. */
    public synchronized void onPlaying() {
        outageStart = -1;
        retries = 0;
    }
}
