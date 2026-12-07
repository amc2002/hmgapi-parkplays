package dev.amc2002.parkplay.ui;

/** How long the start image (shown on a fresh start only) still has to stay: at least MIN_MS in all, no wait beyond. */
final class SplashTiming {
    static final long MIN_MS = 1_000;

    private SplashTiming() {}

    static long remainingMs(long shownAtMs, long nowMs) {
        return Math.max(0, MIN_MS - (nowMs - shownAtMs));
    }
}
