package dev.amc2002.parkplay.play;

/**
 * The position in the title. Car run 4 showed Plex's transcode playlist is absolute after offset=: the first frame of
 * a stream started at 1,160,743 ms was at Media3 position 1,160,000 ms. So Media3's position is used as is. Only a
 * position far below the offset (a zero-based playlist, never seen so far) gets the offset added.
 */
public final class Position {
    static final long SLACK_MS = 30_000; // the server starts at a keyframe a few seconds before the offset

    private Position() {}

    public static long of(long streamOffsetMs, long playerPositionMs) {
        if (playerPositionMs >= streamOffsetMs - SLACK_MS) return playerPositionMs;
        return streamOffsetMs + playerPositionMs;
    }
}
