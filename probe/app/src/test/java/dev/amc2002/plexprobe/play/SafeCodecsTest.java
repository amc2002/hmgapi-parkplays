package dev.amc2002.plexprobe.play;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import org.junit.Test;

public class SafeCodecsTest {
    /** A decoder whose capabilities query throws, like the first H.264 decoder on the EV6 head unit (run 1). */
    private static SafeCodecs.Entry broken(String name, String... types) {
        return new SafeCodecs.Entry(name, false, types) {
            @Override public Object capabilities(String type) { throw new IllegalArgumentException(); }
        };
    }

    private static SafeCodecs.Entry working(String name, boolean encoder, String... types) {
        return new SafeCodecs.Entry(name, encoder, types) {
            @Override public Object capabilities(String type) { return "caps:" + name; }
        };
    }

    @Test public void skipsADecoderWhoseQueryThrowsAndKeepsTheNextOne() {
        SafeCodecs.Result r = SafeCodecs.pick(Arrays.asList(
            broken("OMX.vendor.avc.dec", "video/avc"),
            working("OMX.google.h264.decoder", false, "video/avc")), "video/avc");
        assertEquals(1, r.usable.size());
        assertEquals("OMX.google.h264.decoder", r.usable.get(0).name);
        assertEquals("caps:OMX.google.h264.decoder", r.usable.get(0).capabilities);
        assertEquals(Arrays.asList("OMX.vendor.avc.dec: IllegalArgumentException: null"), r.skipped);
    }

    @Test public void ignoresEncodersAndOtherTypes() {
        SafeCodecs.Result r = SafeCodecs.pick(Arrays.asList(
            working("OMX.vendor.avc.enc", true, "video/avc"),
            working("OMX.vendor.mp3.dec", false, "audio/mpeg"),
            working("OMX.vendor.avc.dec", false, "VIDEO/AVC")), "video/avc");
        assertEquals(1, r.usable.size());
        assertEquals("OMX.vendor.avc.dec", r.usable.get(0).name);
        assertEquals("VIDEO/AVC", r.usable.get(0).codecType);
    }

    @Test public void allBrokenGivesEmptyListNotAnException() {
        SafeCodecs.Result r = SafeCodecs.pick(Arrays.asList(broken("a", "video/avc"), broken("b", "video/avc")), "video/avc");
        assertTrue(r.usable.isEmpty());
        assertEquals(2, r.skipped.size());
    }

    @Test public void keepsFrameworkOrder() {
        List<SafeCodecs.Usable> u = SafeCodecs.pick(Arrays.asList(
            working("first", false, "video/avc"), working("second", false, "video/avc")), "video/avc").usable;
        assertEquals("first", u.get(0).name);
        assertEquals("second", u.get(1).name);
    }
}
