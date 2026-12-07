package dev.amc2002.plexprobe.plex;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.Map;

/** URLs for Plex's universal transcoder: HLS, H.264 + AAC in MPEG-TS, video always transcoded. */
public final class Transcode {
    public static final String START = "/video/:/transcode/universal/start.m3u8";
    public static final String DECISION = "/video/:/transcode/universal/decision";

    private Transcode() {}

    public static String profileExtra(int kbps) {
        return "add-settings(DirectPlayStreamSelection=true)"
            + "+add-limitation(scope=videoCodec&scopeName=*&type=upperBound&name=video.bitrate&value=" + kbps + "&replace=true)"
            + "+add-transcode-target(type=videoProfile&context=streaming&protocol=hls&container=mpegts&videoCodec=h264&audioCodec=aac)";
    }

    public static String url(String base, String endpoint, String ratingKey, Preset p, String session, long offsetMs,
                             Map<String, String> headers) {
        Map<String, String> q = new LinkedHashMap<>();
        q.put("hasMDE", "1");
        q.put("path", "/library/metadata/" + ratingKey);
        q.put("mediaIndex", "0");
        q.put("partIndex", "0");
        q.put("protocol", "hls");
        q.put("fastSeek", "1");
        q.put("directPlay", "0");
        q.put("directStream", "0");
        q.put("directStreamAudio", "0");
        q.put("subtitles", "none");
        q.put("videoResolution", p.resolution);
        q.put("videoQuality", String.valueOf(p.quality));
        q.put("session", session);
        q.put("offset", String.valueOf(offsetMs / 1000));
        q.put("X-Plex-Client-Profile-Extra", profileExtra(p.kbps));
        q.putAll(headers); // players cannot add headers to HLS segment requests
        StringBuilder sb = new StringBuilder(base).append(endpoint).append('?');
        boolean first = true;
        for (Map.Entry<String, String> e : q.entrySet()) {
            if (!first) sb.append('&');
            first = false;
            sb.append(enc(e.getKey())).append('=').append(enc(e.getValue()));
        }
        return sb.toString();
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
