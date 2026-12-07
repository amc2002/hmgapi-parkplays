package dev.amc2002.plexprobe.plex;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.json.JSONArray;
import org.junit.Test;

public class ConnectionsTest {
    // One server (local http, relay https, remote https, remote http, in scrambled order) and one player.
    private static final String RESOURCES = "["
        + "{\"name\":\"PLEX9\",\"provides\":\"server\",\"clientIdentifier\":\"srv1\",\"accessToken\":\"stok\",\"owned\":true,"
        + " \"connections\":["
        + "  {\"protocol\":\"http\",\"uri\":\"http://192.168.100.20:32400\",\"local\":true,\"relay\":false},"
        + "  {\"protocol\":\"https\",\"uri\":\"https://relay.plex.direct:8443\",\"local\":false,\"relay\":true},"
        + "  {\"protocol\":\"http\",\"uri\":\"http://203.0.113.5:32400\",\"local\":0,\"relay\":0},"
        + "  {\"protocol\":\"https\",\"uri\":\"https://203-0-113-5.abc.plex.direct:32400\",\"local\":false,\"relay\":false}"
        + " ]},"
        + "{\"name\":\"Phone\",\"provides\":\"client,player\",\"clientIdentifier\":\"ph\",\"accessToken\":\"x\",\"owned\":true,\"connections\":[]}"
        + "]";

    @Test public void keepsOnlyServers() throws Exception {
        List<Server> s = Connections.parseResources(new JSONArray(RESOURCES));
        assertEquals(1, s.size());
        assertEquals("PLEX9", s.get(0).name);
        assertEquals("srv1", s.get(0).clientIdentifier);
        assertEquals("stok", s.get(0).accessToken);
        assertTrue(s.get(0).owned);
        assertEquals(4, s.get(0).connections.size());
    }

    @Test public void serverAmongOtherRolesIsKept() throws Exception {
        List<Server> s = Connections.parseResources(new JSONArray(
            "[{\"name\":\"S\",\"provides\":\"server,player\",\"clientIdentifier\":\"c\",\"accessToken\":\"t\",\"owned\":1,\"connections\":[]}]"));
        assertEquals(1, s.size());
        assertTrue(s.get(0).owned);
    }

    @Test public void ranksRemoteHttpsThenRemoteHttpThenLocalThenRelay() throws Exception {
        List<Connection> r = Connections.rank(Connections.parseResources(new JSONArray(RESOURCES)).get(0).connections);
        assertEquals("https://203-0-113-5.abc.plex.direct:32400", r.get(0).uri);
        assertEquals("http://203.0.113.5:32400", r.get(1).uri);
        assertEquals("http://192.168.100.20:32400", r.get(2).uri);
        assertEquals("https://relay.plex.direct:8443", r.get(3).uri);
        assertFalse(r.get(1).local);
        assertTrue(r.get(2).local);
        assertTrue(r.get(3).relay);
    }

    @Test public void relayOnlyServerStillHasAConnection() throws Exception {
        List<Server> s = Connections.parseResources(new JSONArray(
            "[{\"name\":\"S\",\"provides\":\"server\",\"clientIdentifier\":\"c\",\"accessToken\":\"t\",\"owned\":true,"
            + "\"connections\":[{\"protocol\":\"https\",\"uri\":\"https://r.plex.direct:8443\",\"local\":false,\"relay\":true}]}]"));
        List<Connection> r = Connections.rank(s.get(0).connections);
        assertEquals(1, r.size());
        assertTrue(r.get(0).relay);
    }
}
