package dev.amc2002.plexprobe.plex;

/** One way to reach a Plex server, from plex.tv resources. */
public final class Connection {
    public final String uri;
    public final boolean local;
    public final boolean relay;
    public final String protocol;

    public Connection(String uri, boolean local, boolean relay, String protocol) {
        this.uri = uri;
        this.local = local;
        this.relay = relay;
        this.protocol = protocol;
    }

    /** "local", "relay" or "remote", as written to the probe log. */
    public String kind() {
        return relay ? "relay" : (local ? "local" : "remote");
    }
}
