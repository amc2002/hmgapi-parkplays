package dev.amc2002.parkplay.play;

/** Counts the app's started screens; tells when the app comes to the front and when it is left entirely. */
public final class ForegroundCounter {
    public interface Listener {
        void entered();
        void left();
    }

    private final Listener l;
    private int started;

    public ForegroundCounter(Listener l) { this.l = l; }

    public synchronized void started() {
        if (started++ == 0) l.entered();
    }

    public synchronized void stopped() {
        if (started > 0 && --started == 0) l.left();
    }
}
