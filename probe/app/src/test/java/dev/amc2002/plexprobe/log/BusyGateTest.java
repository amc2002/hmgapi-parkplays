package dev.amc2002.plexprobe.log;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class BusyGateTest {
    @Test public void secondTapIsRefusedWhileBusy() {
        BusyGate g = new BusyGate();
        assertTrue(g.tryEnter("3 Sign in"));
        assertFalse(g.tryEnter("8a Servers"));
        assertEquals("3 Sign in", g.current());
    }

    @Test public void freeAgainAfterExit() {
        BusyGate g = new BusyGate();
        assertTrue(g.tryEnter("3 Sign in"));
        g.exit();
        assertNull(g.current());
        assertTrue(g.tryEnter("8a Servers"));
    }
}
