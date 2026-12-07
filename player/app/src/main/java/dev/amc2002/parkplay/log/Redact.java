package dev.amc2002.parkplay.log;

import java.util.regex.Pattern;

/**
 * Removes Plex tokens from any text before it reaches the log, and (0.14.0) server addresses: plex.direct hosts
 * become {@code <server>.plex.direct} and IP addresses {@code <ip>}, so a log can be posted in a public issue.
 */
public final class Redact {
    private static final Pattern QUERY = Pattern.compile("(?i)(X-Plex-Token(?:=|%3D|:\\s*))[^&\\s\"'<>]+");
    private static final Pattern JSON = Pattern.compile("(?i)(\"(?:authToken|accessToken|token)\"\\s*:\\s*\")[^\"]*(\")");
    /** Plex's per-server host: the address in dashes, then the server's 32-hex id. */
    private static final Pattern PLEX_DIRECT = Pattern.compile("(?i)[0-9a-z-]+\\.[0-9a-f]{32}\\.plex\\.direct");
    /** Four dot-separated numbers, not part of a longer dotted run (a build like 0000.V015.012.260507 has letters). */
    private static final Pattern IPV4 = Pattern.compile("(?<!\\d)(?<!\\d\\.)(?:\\d{1,3}\\.){3}\\d{1,3}(?!\\.?\\d)");
    /** IPv6: hex groups with "::" or at least three colons, so a time like 22:31:36 stays. */
    private static final Pattern IPV6 = Pattern.compile(
        "(?i)(?<![0-9a-f:])(?:[0-9a-f]{0,4}:){2,7}[0-9a-f]{0,4}(?![0-9a-f:])");

    /** Hosts of the server connections the app uses (a server on its own domain name has no plex.direct form). */
    private static final java.util.Set<String> SERVERS = new java.util.concurrent.CopyOnWriteArraySet<String>();
    private static final Pattern URL_HOST = Pattern.compile("^[a-z][a-z0-9+.-]*://([^/:?#\\s\\[\\]]+)", Pattern.CASE_INSENSITIVE);

    private Redact() {}

    /** Masks {@code host} as {@code <server>} in every later text (blank and placeholder names are ignored). */
    public static void server(String host) {
        if (host == null) return;
        String h = host.trim();
        if (h.length() < 4 || !h.contains(".")) return; // "lan", "?" and the like are no address
        SERVERS.add(h);
    }

    /** As {@link #server(String)}, for the host of a connection URL such as {@code https://host:32400}. */
    public static void serverUrl(String url) {
        if (url == null) return;
        java.util.regex.Matcher m = URL_HOST.matcher(url.trim());
        if (m.find()) server(m.group(1));
    }

    public static String text(String s) {
        if (s == null) return "null";
        String r = QUERY.matcher(s).replaceAll("$1<redacted>");
        r = JSON.matcher(r).replaceAll("$1<redacted>$2");
        r = PLEX_DIRECT.matcher(r).replaceAll("<server>.plex.direct");
        for (String h : SERVERS) r = r.replace(h, "<server>");
        r = IPV4.matcher(r).replaceAll("<ip>");
        java.util.regex.Matcher m = IPV6.matcher(r);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String g = m.group();
            boolean v6 = g.contains("::") || g.length() - g.replace(":", "").length() >= 3;
            m.appendReplacement(out, v6 ? "<ip>" : java.util.regex.Matcher.quoteReplacement(g));
        }
        m.appendTail(out);
        return out.toString();
    }
}
