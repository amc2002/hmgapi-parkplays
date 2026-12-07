package dev.amc2002.plexprobe.play;

import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import java.util.ArrayList;
import java.util.List;

/** The head unit's MediaCodecList as SafeCodecs entries (API 16+ calls only). */
public final class PlatformCodecs {
    private PlatformCodecs() {}

    public static List<SafeCodecs.Entry> entries() {
        List<SafeCodecs.Entry> out = new ArrayList<>();
        int n = MediaCodecList.getCodecCount();
        for (int i = 0; i < n; i++) {
            final MediaCodecInfo info;
            try {
                info = MediaCodecList.getCodecInfoAt(i);
            } catch (Throwable t) {
                continue;
            }
            out.add(new SafeCodecs.Entry(info.getName(), info.isEncoder(), info.getSupportedTypes()) {
                @Override public Object capabilities(String type) {
                    return info.getCapabilitiesForType(type);
                }
            });
        }
        return out;
    }
}
