package dev.amc2002.parkplay.plex;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

/** Poster URLs resized by the server, so the head unit downloads only what it shows. */
public final class Images {
    private Images() {}

    public static String poster(String base, String path, int w, int h, String token) {
        return base + "/photo/:/transcode?width=" + w + "&height=" + h + "&minSize=1&upscale=0&url=" + enc(path)
            + "&X-Plex-Token=" + enc(token);
    }

    private static String enc(String s) {
        try {
            return URLEncoder.encode(s, "UTF-8");
        } catch (UnsupportedEncodingException e) {
            throw new IllegalStateException(e);
        }
    }
}
