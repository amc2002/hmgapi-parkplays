package dev.amc2002.plexprobe.steps;

import android.app.ActivityManager;
import android.content.Context;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.os.Build;
import android.os.StatFs;
import dev.amc2002.plexprobe.ProbeState;
import dev.amc2002.plexprobe.log.StepRunner;
import dev.amc2002.plexprobe.net.Http;
import dev.amc2002.plexprobe.util.Sizes;
import dev.amc2002.plexprobe.log.Errors;
import hmgapi.client.HmgApi;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.util.Collections;
import java.util.Map;
import org.json.JSONObject;

/** Spec tests 1 (device, storage, memory), 2 (network) and 7 (app data size). Never logs Build.SERIAL. */
public final class DeviceSteps {
    private DeviceSteps() {}

    public static void device(final Context c, StepRunner r) {
        r.run("1-build", () -> "model=" + Build.MODEL + " display=" + Build.DISPLAY + " sdk=" + Build.VERSION.SDK_INT
            + " abi=" + Build.CPU_ABI);
        r.run("1-storage", () -> {
            StatFs s = new StatFs("/data");
            long bs = s.getBlockSizeLong();
            return "/data free=" + (s.getAvailableBlocksLong() * bs >> 20) + "MB total=" + (s.getBlockCountLong() * bs >> 20) + "MB";
        });
        r.run("1-memory", () -> {
            ActivityManager am = (ActivityManager) c.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            am.getMemoryInfo(mi);
            return "avail=" + (mi.availMem >> 20) + "MB total=" + memTotalMb() + "MB low=" + mi.lowMemory
                + " memoryClass=" + am.getMemoryClass() + "MB largeMemoryClass=" + am.getLargeMemoryClass()
                + "MB heapMax=" + (Runtime.getRuntime().maxMemory() >> 20) + "MB";
        });
        // One line per decoder and type, each query on its own: shows exactly which decoder throws (run 1: the
        // single combined query failed with IllegalArgumentException and no detail).
        r.run("1-decoders", () -> {
            int ok = 0, bad = 0;
            for (int i = 0; i < MediaCodecList.getCodecCount(); i++) {
                MediaCodecInfo info;
                try {
                    info = MediaCodecList.getCodecInfoAt(i);
                } catch (Throwable t) {
                    ProbeState.log.line("1-codec", "#" + i + " getCodecInfoAt: " + Errors.describe(t));
                    bad++;
                    continue;
                }
                if (info.isEncoder()) continue;
                for (String t : info.getSupportedTypes()) {
                    String lt = t.toLowerCase(java.util.Locale.US);
                    if (!lt.equals("video/avc") && !lt.equals("video/hevc") && !lt.equals("audio/mp4a-latm")) continue;
                    try {
                        int maxLevel = 0;
                        for (MediaCodecInfo.CodecProfileLevel pl : info.getCapabilitiesForType(t).profileLevels) {
                            maxLevel = Math.max(maxLevel, pl.level);
                        }
                        ProbeState.log.line("1-codec", "#" + i + " " + info.getName() + " " + t + " ok maxLevel=0x" + Integer.toHexString(maxLevel));
                        ok++;
                    } catch (Throwable e) {
                        ProbeState.log.line("1-codec", "#" + i + " " + info.getName() + " " + t + " THROWS " + Errors.describe(e));
                        bad++;
                    }
                }
            }
            return ok + " decoder queries ok, " + bad + " threw (see 1-codec lines)";
        });
        r.run("1-car", () -> {
            Map<String, String> v = HmgApi.connect().vehicle("gear.park", "driving.restricted");
            return "gear.park=" + v.get("gear.park") + " driving.restricted=" + v.get("driving.restricted");
        });
    }

    public static void network(final Context c, StepRunner r) {
        r.run("2-wifi", () -> {
            JSONObject w = HmgApi.homeWifi();
            return w == null ? "no answer" : "state=" + w.optString("state") + " rssi=" + w.optString("rssi");
        });
        String sys = r.run("2-tls-system", () -> httpsProbe(Http.Mode.SYSTEM));
        String bun = r.run("2-tls-bundled", () -> httpsProbe(Http.Mode.TLS12_BUNDLED));
        ProbeState.prefs(c).edit()
            .putBoolean("tlsSystemOk", sys.startsWith("PASS"))
            .putBoolean("tlsBundledOk", bun.startsWith("PASS"))
            .apply();
    }

    public static void dataSize(final Context c, StepRunner r) {
        r.run("7-data", () -> "dataDir=" + (Sizes.dirBytes(new File(c.getApplicationInfo().dataDir)) >> 10) + "KB cacheDir="
            + (Sizes.dirBytes(c.getCacheDir()) >> 10) + "KB");
    }

    private static String httpsProbe(Http.Mode m) throws Exception {
        Http.Response res = Http.request("GET", "https://plex.tv/api/v2/ping", Collections.<String, String>emptyMap(), m);
        return "plex.tv HTTP " + res.code + " in " + res.millis + "ms";
    }

    private static long memTotalMb() {
        try (BufferedReader br = new BufferedReader(new FileReader("/proc/meminfo"))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.startsWith("MemTotal:")) return Long.parseLong(line.replaceAll("[^0-9]", "")) >> 10;
            }
        } catch (Exception ignored) {
            // reported as -1
        }
        return -1;
    }
}
