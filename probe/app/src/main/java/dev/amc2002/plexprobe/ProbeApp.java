package dev.amc2002.plexprobe;

import androidx.multidex.MultiDexApplication;
import dev.amc2002.plexprobe.log.Errors;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Records any crash in the report (or, before the report is open, in probe-crash-*.txt, which the export copies). */
public class ProbeApp extends MultiDexApplication {
    @Override
    public void onCreate() {
        super.onCreate();
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override public void uncaughtException(Thread th, Throwable e) {
                String line = "CRASH in thread " + th.getName() + ": " + Errors.describe(e);
                try {
                    if (ProbeState.log != null) {
                        ProbeState.log.line("crash", line);
                    } else {
                        String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(new Date());
                        Writer w = new OutputStreamWriter(new FileOutputStream(new File(getFilesDir(), "probe-crash-" + stamp + ".txt"), true), "UTF-8");
                        w.write(line + "\n");
                        w.close();
                    }
                } catch (Throwable ignored) {
                    // never let the crash recorder hide the crash
                }
                if (previous != null) previous.uncaughtException(th, e);
            }
        });
    }
}
