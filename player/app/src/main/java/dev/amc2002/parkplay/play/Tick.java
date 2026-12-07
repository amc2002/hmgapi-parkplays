package dev.amc2002.parkplay.play;

/** The player's once-a-second tick: overlay, long-stall step-down, "playing" report. PlayerActivity is the Host. */
public final class Tick {

    public interface Host {
        boolean hasPlayer();
        boolean isPlaying();
        void updateOverlay();
        boolean longStall(long elapsedMs);
        void stepDown();
        boolean reportDue(long wallMs);
        void report();
    }

    private Tick() {}

    public static void run(Host h, long elapsedMs, long wallMs) {
        if (!h.hasPlayer()) return;
        h.updateOverlay();
        if (h.longStall(elapsedMs)) {
            h.stepDown(); // releases the player and starts a new stream: nothing more this tick (car run 12 crash)
            return;
        }
        if (h.isPlaying() && h.reportDue(wallMs)) h.report();
    }
}
