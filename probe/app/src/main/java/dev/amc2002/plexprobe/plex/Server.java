package dev.amc2002.plexprobe.plex;

import java.util.List;

/** A Plex Media Server the account can reach. accessToken is the token to send to this server. */
public final class Server {
    public final String name;
    public final String clientIdentifier;
    public final String accessToken;
    public final boolean owned;
    public final List<Connection> connections;

    public Server(String name, String clientIdentifier, String accessToken, boolean owned, List<Connection> connections) {
        this.name = name;
        this.clientIdentifier = clientIdentifier;
        this.accessToken = accessToken;
        this.owned = owned;
        this.connections = connections;
    }
}
