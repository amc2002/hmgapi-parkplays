package dev.amc2002.plexprobe.play;

/** What one 60-second playback test measured. */
public final class PlaybackStats {
    private long startedAt = -1;
    private long firstFrameAt = -1;
    private int rebuffers;
    private int dropped;
    private int errors;
    private String firstError;

    public synchronized void started(long ms) { startedAt = ms; }

    public synchronized void firstFrame(long ms) {
        if (firstFrameAt < 0) firstFrameAt = ms;
    }

    /** The player is buffering: a stall only once the picture has started. */
    public synchronized void buffering() {
        if (firstFrameAt >= 0) rebuffers++;
    }

    public synchronized void rebuffer() { rebuffers++; }

    public synchronized void dropped(int n) { dropped += n; }

    /** The decoder's own running total (Media3 DecoderCounters); the listener only reports every 50 drops. */
    public synchronized void decoderDropped(int total) { dropped = Math.max(dropped, total); }

    public synchronized void error(String e) {
        if (errors == 0) firstError = e;
        errors++;
    }

    public synchronized boolean hasFrame() { return firstFrameAt >= 0; }

    public synchronized String summary() {
        String ttff = firstFrameAt >= 0 && startedAt >= 0 ? String.valueOf(firstFrameAt - startedAt) : "-";
        return "ttff=" + ttff + " rebuffers=" + rebuffers + " dropped=" + dropped + " errors=" + errors
            + (errors > 0 ? ": " + firstError : "");
    }
}
