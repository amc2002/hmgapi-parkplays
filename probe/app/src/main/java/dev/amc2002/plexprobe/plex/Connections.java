package dev.amc2002.plexprobe.plex;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Parses GET https://plex.tv/api/v2/resources?includeHttps=1&includeRelay=1 and orders a server's connections. */
public final class Connections {
    private Connections() {}

    public static List<Server> parseResources(JSONArray a) throws JSONException {
        List<Server> out = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            JSONObject r = a.getJSONObject(i);
            if (!isServer(r.optString("provides", ""))) continue;
            List<Connection> cs = new ArrayList<>();
            JSONArray ca = r.optJSONArray("connections");
            for (int j = 0; ca != null && j < ca.length(); j++) {
                JSONObject c = ca.getJSONObject(j);
                cs.add(new Connection(c.getString("uri"), flag(c, "local"), flag(c, "relay"), c.optString("protocol", "")));
            }
            out.add(new Server(r.optString("name", ""), r.optString("clientIdentifier", ""),
                r.optString("accessToken", null), flag(r, "owned"), cs));
        }
        return out;
    }

    /** Remote non-relay https, remote non-relay http, local, relay last; stable within a rank. */
    public static List<Connection> rank(List<Connection> c) {
        List<Connection> r = new ArrayList<>(c);
        Collections.sort(r, new Comparator<Connection>() {
            @Override public int compare(Connection a, Connection b) {
                return score(a) - score(b);
            }
        });
        return r;
    }

    private static int score(Connection c) {
        if (c.relay) return 3;
        if (c.local) return 2;
        return "https".equals(c.protocol) ? 0 : 1;
    }

    private static boolean isServer(String provides) {
        for (String p : provides.split(",")) if ("server".equals(p.trim())) return true;
        return false;
    }

    /** Plex sends these as true/false or 1/0. */
    private static boolean flag(JSONObject o, String key) {
        Object v = o.opt(key);
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof Number) return ((Number) v).intValue() != 0;
        return "true".equalsIgnoreCase(String.valueOf(v)) || "1".equals(String.valueOf(v));
    }
}
