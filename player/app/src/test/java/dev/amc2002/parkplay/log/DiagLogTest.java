package dev.amc2002.parkplay.log;

import static org.junit.Assert.assertEquals;

import java.io.StringWriter;
import java.util.TimeZone;
import org.junit.Test;

public class DiagLogTest {
    @Test public void linesAreTimestampedTaggedAndRedacted() {
        StringWriter out = new StringWriter();
        new DiagLog(out, () -> 0L, TimeZone.getTimeZone("UTC")).line("player", "GET x?X-Plex-Token=secret");
        assertEquals("00:00:00.000 [player] GET x?X-Plex-Token=<redacted>\n", out.toString());
    }

    @Test public void listenerSeesTheSameLine() {
        final StringBuilder seen = new StringBuilder();
        DiagLog log = new DiagLog(new StringWriter(), () -> 0L, TimeZone.getTimeZone("UTC"));
        log.setListener(l -> seen.append(l));
        log.line("audio", "ok");
        assertEquals("00:00:00.000 [audio] ok", seen.toString());
    }
}
