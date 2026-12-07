package dev.amc2002.plexprobe.log;

/** One probe step at a time: a second tap while a step runs is refused instead of queued. */
public final class BusyGate {
    private String current;

    public synchronized boolean tryEnter(String label) {
        if (current != null) return false;
        current = label;
        return true;
    }

    public synchronized String current() { return current; }

    public synchronized void exit() { current = null; }
}
