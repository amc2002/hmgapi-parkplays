package dev.amc2002.parkplay.play;

/**
 * 0.12.0: steps quality down before a stall when the link cannot keep up: 3 media segments in a row, after the stream's
 * first frame, that took longer to load than they play (car run 13: segments at 3.0-3.9 Mb/s on the 4 Mb/s 720p stream,
 * with 8-10 s waits). Load time against play time, not Mb/s against the requested bitrate: a variable-bitrate stream's
 * small segments and the transcoder's own wait made Mb/s misleading (0.12.0 review). Segments before the first frame
 * do not count (the transcoder is still starting), nor do loads with no measured time or no known media length; those
 * neither count nor break a run. One SpeedWatch per player; {@link #reset()} on every new stream.
 */
public final class SpeedWatch {
    static final int RUN = 3;

    private boolean playing;
    private int slowRun;

    /** Call on every new stream (start, seek, quality change, retry). */
    public void reset() {
        playing = false;
        slowRun = 0;
    }

    /** Call when the stream shows its first frame. */
    public void firstFrame() {
        playing = true;
    }

    /** One loaded video segment; true when it is the 3rd in a row that loaded slower than real time (run starts over). */
    public boolean segment(long loadMs, long mediaMs) {
        if (!playing || loadMs <= 0 || mediaMs <= 0) return false;
        if (loadMs <= mediaMs) {
            slowRun = 0;
            return false;
        }
        if (++slowRun < RUN) return false;
        slowRun = 0;
        return true;
    }
}
