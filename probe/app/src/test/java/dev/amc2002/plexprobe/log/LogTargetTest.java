package dev.amc2002.plexprobe.log;

import static org.junit.Assert.assertEquals;
import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import org.junit.Test;

public class LogTargetTest {
    @Test public void firstUsbFolderWins() {
        assertEquals(new File("/storage/usb0/PlexProbe/probe-20261201-090000.txt"),
            LogTarget.pick(Arrays.asList("/storage/usb0/PlexProbe", "/storage/usb1/PlexProbe"), new File("/f"), "20261201-090000"));
    }
    @Test public void noStickUsesFallback() {
        assertEquals(new File("/f/probe-s.txt"), LogTarget.pick(Collections.<String>emptyList(), new File("/f"), "s"));
    }
    @Test public void nullListUsesFallback() {
        assertEquals(new File("/f/probe-s.txt"), LogTarget.pick(null, new File("/f"), "s"));
    }
}
