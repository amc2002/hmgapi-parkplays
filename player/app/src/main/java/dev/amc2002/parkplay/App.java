package dev.amc2002.parkplay;

import android.app.Activity;
import android.os.Bundle;
import androidx.multidex.MultiDexApplication;
import dev.amc2002.parkplay.play.AudioFocusHolder;
import dev.amc2002.parkplay.play.ForegroundCounter;
import dev.amc2002.parkplay.log.DiagLog;
import dev.amc2002.parkplay.log.Errors;
import dev.amc2002.parkplay.log.LogTrim;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.StringWriter;
import java.util.TimeZone;

/**
 * Opens the diagnostics log (files/player-log.txt, trimmed to its last 256 KB; the mod's export service copies it to
 * the stick's ParkPlays folder) and records any crash in it.
 */
public class App extends MultiDexApplication {
    public static final long LOG_MAX_BYTES = 256 * 1024;
    /** Never null after onCreate. */
    public static DiagLog log = new DiagLog(new StringWriter(), System::currentTimeMillis, TimeZone.getDefault());
    /** Holds audio focus while any screen of the app is in front (car run 4: radio came on at Back). */
    public static AudioFocusHolder focus;

    @Override
    public void onCreate() {
        super.onCreate();
        File f = new File(getFilesDir(), "player-log.txt");
        try {
            LogTrim.trim(f, LOG_MAX_BYTES);
            log = new DiagLog(new OutputStreamWriter(new FileOutputStream(f, true), "UTF-8"),
                System::currentTimeMillis, TimeZone.getDefault());
        } catch (Exception e) {
            log.line("app", "cannot open player-log.txt: " + Errors.describe(e));
        }
        log.line("app", "ParkPlays " + BuildInfo.VERSION + " started");
        focus = new AudioFocusHolder(this);
        final ForegroundCounter fg = new ForegroundCounter(new ForegroundCounter.Listener() {
            @Override public void entered() { focus.hold("app opened"); }
            @Override public void left() { log.line("focus", "focus kept after leaving (silence instead of the radio)"); }
        });
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override public void onActivityStarted(Activity a) { fg.started(); }
            @Override public void onActivityStopped(Activity a) { fg.stopped(); }
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityResumed(Activity a) {}
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}
            @Override public void onActivityDestroyed(Activity a) {}
        });
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread th, Throwable e) {
                try {
                    log.line("crash", "CRASH in thread " + th.getName() + ": " + Errors.describe(e));
                } catch (Throwable ignored) {
                    // never let the crash recorder hide the crash
                }
                if (previous != null) previous.uncaughtException(th, e);
            }
        });
    }
}
