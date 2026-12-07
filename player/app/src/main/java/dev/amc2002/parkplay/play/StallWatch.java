package dev.amc2002.parkplay.play;

/**
 * Decides when to step quality down (0.12.0 numbers, tester-approved 2026-12-05):
 * <ul>
 * <li>{@link #stall(long)}: 3 counted stalls (buffering after the first frame) within 120 s; the count then restarts.</li>
 * <li>{@link #longStall(long)} after the first frame: one wait of 8 s, counted from the later of the buffering start and
 * the first frame (car run 7); 5 s once this title has had a long stall or a quality drop ("quicker after that").</li>
 * <li>{@link #longStall(long)} before the first frame (start, seek, quality change): one wait of 15 s (car run 13: a 30 s
 * wait after a seek never stepped down; normal starts took 4-10 s), but only once this stream has loaded something:
 * during a dropout nothing loads, and a dead network is not a slow start (0.12.0 review).</li>
 * </ul>
 * One StallWatch per title: {@link #reset()} starts a new stream but keeps "quicker".
 * Times are any monotonic clock in ms (the app uses SystemClock.elapsedRealtime()).
 */
public final class StallWatch {
    static final int COUNT = 3;
    static final long WINDOW_MS = 120_000L;
    static final long LONG_MS = 8_000L;
    static final long QUICK_MS = 5_000L;
    static final long BEFORE_FIRST_FRAME_MS = 15_000L;

    private final long[] times = new long[COUNT];
    private int n;
    private boolean playing;
    private long firstFrameAt = -1;
    private long bufferingSince = -1;
    private boolean longFired;
    private boolean quick; // this title had a long stall or a quality drop: later long stalls count at QUICK_MS
    private boolean loadedSinceReset; // this stream loaded something (playlist or segment): the network is up

    /** Call when the stream shows its first frame. */
    public void firstFrame(long nowMs) {
        playing = true;
        firstFrameAt = nowMs;
    }

    /** Call on every new stream (start, seek, quality change). */
    public void reset() {
        playing = false;
        n = 0;
        firstFrameAt = -1;
        bufferingSince = -1;
        longFired = false;
        loadedSinceReset = false;
    }

    /** Call when any load of this stream completes (playlist or segment). */
    public void loaded() {
        loadedSinceReset = true;
    }

    /** Call when the player is ready to play again: the current wait is over. */
    public void ready() {
        bufferingSince = -1;
        longFired = false;
    }

    /** Records that the player started buffering at nowMs; true when this is the 3rd counted stall within 120 s. */
    public boolean stall(long nowMs) {
        if (bufferingSince < 0) bufferingSince = nowMs;
        if (!playing) return false;
        // drop counted stalls older than the window
        int keep = 0;
        for (int i = 0; i < n; i++) {
            if (nowMs - times[i] <= WINDOW_MS) times[keep++] = times[i];
        }
        n = keep;
        times[n++] = nowMs;
        if (n >= COUNT) {
            n = 0;
            return true;
        }
        return false;
    }

    /** Call when quality stepped down (any rule): later long stalls in this title count at QUICK_MS. */
    public void qualityDropped() {
        quick = true;
    }

    /**
     * True once per wait: buffering for 8 s (5 s once quicker) since the later of its start and the first frame, or,
     * before the stream's first frame, for 15 s since the buffering started.
     */
    public boolean longStall(long nowMs) {
        if (bufferingSince < 0 || longFired) return false;
        if (!playing) {
            if (!loadedSinceReset || nowMs - bufferingSince < BEFORE_FIRST_FRAME_MS) return false;
        } else if (nowMs - Math.max(bufferingSince, firstFrameAt) < (quick ? QUICK_MS : LONG_MS)) {
            return false;
        }
        longFired = true;
        quick = true;
        return true;
    }
}
