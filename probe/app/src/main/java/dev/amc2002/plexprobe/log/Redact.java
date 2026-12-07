package dev.amc2002.plexprobe.log;

import java.util.regex.Pattern;

/** Removes Plex tokens from any text before it reaches the log. */
public final class Redact {
    private static final Pattern QUERY = Pattern.compile("(?i)(X-Plex-Token(?:=|%3D|:\\s*))[^&\\s\"'<>]+");
    private static final Pattern JSON = Pattern.compile("(?i)(\"(?:authToken|accessToken|token)\"\\s*:\\s*\")[^\"]*(\")");

    private Redact() {}

    public static String text(String s) {
        if (s == null) return "null";
        String r = QUERY.matcher(s).replaceAll("$1<redacted>");
        return JSON.matcher(r).replaceAll("$1<redacted>$2");
    }
}
