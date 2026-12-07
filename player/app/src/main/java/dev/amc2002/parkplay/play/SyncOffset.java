package dev.amc2002.parkplay.play;

/**
 * Picture-to-sound offset set by the Sync button. The player's clock follows the audio; reporting the audio position
 * this much later in the title makes each frame show that much earlier. Positive = picture earlier (sound was ahead),
 * negative = picture later (sound was behind). Car run 8: sound ahead on the head unit; car run 9: in sync at 0 that
 * day, so 0.10.4 goes both ways. 0.12.0 goes negative first (runs 10-12 settled at -50 to -150):
 * taps 0, -50 ... -300, then +300 ... +50, back to 0.
 */
public final class SyncOffset {
    public static final int STEP_MS = 50;
    public static final int MAX_MS = 300;

    private SyncOffset() {}

    /** The nearest step toward 0, within -MAX_MS..MAX_MS. */
    public static int clamp(int ms) {
        if (ms >= MAX_MS) return MAX_MS;
        if (ms <= -MAX_MS) return -MAX_MS;
        return ms / STEP_MS * STEP_MS; // Java's division truncates toward 0
    }

    /** The value after one tap: down to -MAX_MS first, then from +MAX_MS down to 0. */
    public static int next(int ms) {
        int c = clamp(ms);
        return c <= -MAX_MS ? MAX_MS : c - STEP_MS;
    }

    /**
     * Shifts an audio position (µs) by the offset, never below 0 (a negative offset at the very start of a title).
     * Media3's "no position yet" (Long.MIN_VALUE) passes through.
     */
    public static long shiftUs(long positionUs, int offsetMs) {
        if (positionUs == Long.MIN_VALUE) return positionUs;
        return Math.max(0L, positionUs + offsetMs * 1000L);
    }

    public static String label(int ms) {
        return "Sync " + (ms > 0 ? "+" : "") + ms + " ms";
    }
}
