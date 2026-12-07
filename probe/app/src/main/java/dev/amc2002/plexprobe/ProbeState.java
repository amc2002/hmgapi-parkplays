package dev.amc2002.plexprobe;

import android.content.Context;
import android.content.SharedPreferences;
import dev.amc2002.plexprobe.log.ProbeLog;
import dev.amc2002.plexprobe.log.StepRunner;
import java.io.File;

/** Process-wide probe state shared by the probe screen and the player screens. */
public final class ProbeState {
    public static ProbeLog log;
    public static StepRunner runner;
    public static File logFile;

    private ProbeState() {}

    public static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences("probe", Context.MODE_PRIVATE);
    }

    /** Lifecycle evidence for spec test 6 (the car closing the app outside P). */
    public static void lifecycle(String activity, String event) {
        if (log != null) log.line("lifecycle", activity + " " + event);
    }
}
