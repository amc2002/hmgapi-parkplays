package dev.amc2002.plexprobe.log;

import java.io.IOException;
import java.io.Writer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** One line per event, redacted, flushed at once so a killed app still leaves its last line. */
public final class ProbeLog {
    /** Time source (java.time is not available on API 19). */
    public interface Clock { long millis(); }

    /** Gets every written line (already redacted), e.g. to show it on screen. */
    public interface Listener { void line(String formatted); }

    private final Writer out;
    private final Clock clock;
    private final SimpleDateFormat fmt;
    private volatile Listener listener;

    public ProbeLog(Writer out, Clock clock, TimeZone zone) {
        this.out = out;
        this.clock = clock;
        this.fmt = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
        this.fmt.setTimeZone(zone);
    }

    public void setListener(Listener l) { listener = l; }

    public synchronized void line(String step, String msg) {
        String text = fmt.format(new Date(clock.millis())) + " [" + step + "] " + Redact.text(msg);
        try {
            out.write(text + "\n");
            out.flush();
        } catch (IOException ignored) {
            // A failed log write must never stop a probe step.
        }
        Listener l = listener;
        if (l != null) l.line(text);
    }
}
