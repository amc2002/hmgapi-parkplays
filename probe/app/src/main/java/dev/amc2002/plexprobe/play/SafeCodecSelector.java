package dev.amc2002.plexprobe.play;

import android.media.MediaCodecInfo.CodecCapabilities;
import androidx.annotation.OptIn;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.mediacodec.MediaCodecInfo;
import androidx.media3.exoplayer.mediacodec.MediaCodecSelector;
import dev.amc2002.plexprobe.ProbeState;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Media3 decoder chooser that skips decoders whose capabilities query throws (hypothesis test, probe 0.1.2). */
@OptIn(markerClass = UnstableApi.class)
public final class SafeCodecSelector implements MediaCodecSelector {
    @Override
    public List<MediaCodecInfo> getDecoderInfos(String mimeType, boolean requiresSecureDecoder, boolean requiresTunnelingDecoder) {
        if (requiresSecureDecoder || requiresTunnelingDecoder) return Collections.emptyList(); // Plex streams need neither
        SafeCodecs.Result r = SafeCodecs.pick(PlatformCodecs.entries(), mimeType);
        List<MediaCodecInfo> out = new ArrayList<>();
        StringBuilder names = new StringBuilder();
        for (SafeCodecs.Usable u : r.usable) {
            String lower = u.name.toLowerCase(Locale.US);
            boolean software = lower.startsWith("omx.google.") || lower.startsWith("omx.ffmpeg.");
            out.add(MediaCodecInfo.newInstance(u.name, mimeType, u.codecType, (CodecCapabilities) u.capabilities,
                !software, software, !lower.startsWith("omx.google."), false, false));
            names.append(names.length() == 0 ? "" : ", ").append(u.name);
        }
        if (ProbeState.log != null) {
            ProbeState.log.line("codec-select", mimeType + " usable=[" + names + "] skipped=" + r.skipped);
        }
        return out;
    }
}
