package dev.amc2002.plexprobe.log;

import java.io.File;
import java.util.List;

/** Where the probe report goes: the first HMG-API USB folder, else the app's own files dir. */
public final class LogTarget {
    private LogTarget() {}

    public static File pick(List<String> usbFolders, File fallbackDir, String stamp) {
        String name = "probe-" + stamp + ".txt";
        if (usbFolders != null && !usbFolders.isEmpty()) return new File(usbFolders.get(0), name);
        return new File(fallbackDir, name);
    }
}
