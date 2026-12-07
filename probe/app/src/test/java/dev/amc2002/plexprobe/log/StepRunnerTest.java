package dev.amc2002.plexprobe.log;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import java.io.IOException;
import java.io.StringWriter;
import java.util.TimeZone;
import org.junit.Before;
import org.junit.Test;

public class StepRunnerTest {
    private StringWriter out;
    private StepRunner runner;

    @Before public void setUp() {
        out = new StringWriter();
        // 2026-12-01 14:05:06.789 UTC
        ProbeLog log = new ProbeLog(out, () -> 1796133906789L, TimeZone.getTimeZone("UTC"));
        runner = new StepRunner(log);
    }

    @Test public void passReturnsAndLogsResult() {
        assertEquals("PASS 42", runner.run("2a", () -> "42"));
        assertEquals("14:05:06.789 [2a] PASS 42\n", out.toString());
    }
    @Test public void failNamesExceptionAndKeepsGoing() {
        assertEquals("FAIL SSLHandshakeException: boom", runner.run("2b", () -> { throw new javax.net.ssl.SSLHandshakeException("boom"); }));
        assertTrue(out.toString().contains("[2b] FAIL SSLHandshakeException: boom"));
        assertEquals("PASS ok", runner.run("2c", () -> "ok"));
    }
    @Test public void failMessageIsRedacted() {
        assertEquals("FAIL IOException: url?X-Plex-Token=<redacted>", runner.run("3", () -> { throw new IOException("url?X-Plex-Token=secret"); }));
        assertFalse(out.toString().contains("secret"));
    }
    @Test public void passResultIsRedacted() {
        assertEquals("PASS {\"authToken\":\"<redacted>\"}", runner.run("3", () -> "{\"authToken\":\"secret\"}"));
        assertFalse(out.toString().contains("secret"));
    }
    @Test public void runtimeExceptionIsCaughtToo() {
        assertEquals("FAIL NullPointerException: null", runner.run("x", () -> { throw new NullPointerException(); }));
    }
    @Test public void logLineIsRedacted() {
        new ProbeLog(out, () -> 0L, TimeZone.getTimeZone("UTC")).line("h", "X-Plex-Token: abc");
        assertEquals("00:00:00.000 [h] X-Plex-Token: <redacted>\n", out.toString());
    }

    @Test public void listenerGetsEveryRedactedLine() {
        final StringBuilder seen = new StringBuilder();
        ProbeLog log = new ProbeLog(new StringWriter(), () -> 0L, TimeZone.getTimeZone("UTC"));
        log.setListener(line -> seen.append(line).append('|'));
        new StepRunner(log).run("4b", () -> "url?X-Plex-Token=secret");
        assertEquals("00:00:00.000 [4b] PASS url?X-Plex-Token=<redacted>|", seen.toString());
    }

    @Test public void recordWithoutAnOpenReportDoesNotCrash() {
        assertEquals("FAIL no report open (restart Plex Probe)", StepRunner.record(null, "4b", () -> "x"));
    }
}
