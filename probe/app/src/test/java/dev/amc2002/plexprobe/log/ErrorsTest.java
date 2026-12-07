package dev.amc2002.plexprobe.log;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ErrorsTest {
    private static Throwable chain() {
        IllegalArgumentException root = new IllegalArgumentException();
        root.setStackTrace(new StackTraceElement[] {
            new StackTraceElement("android.media.MediaCodecInfo", "getCapabilitiesForType", "MediaCodecInfo.java", 210),
            new StackTraceElement("androidx.media3.exoplayer.mediacodec.MediaCodecUtil", "getDecoderInfosInternal", "MediaCodecUtil.java", 408),
            new StackTraceElement("x.Y", "z", "Y.java", 1),
            new StackTraceElement("x.Y", "deep", "Y.java", 2)});
        Exception mid = new Exception("Decoder query failed", root);
        return new RuntimeException("playback", mid);
    }

    @Test public void causeChainThenTopThreeFramesOfTheRoot() {
        assertEquals("RuntimeException: playback <- Exception: Decoder query failed <- IllegalArgumentException: null"
            + " @ android.media.MediaCodecInfo.getCapabilitiesForType:210"
            + " | androidx.media3.exoplayer.mediacodec.MediaCodecUtil.getDecoderInfosInternal:408"
            + " | x.Y.z:1", Errors.describe(chain()));
    }

    @Test public void singleExceptionWithoutFrames() {
        Exception e = new Exception("boom");
        e.setStackTrace(new StackTraceElement[0]);
        assertEquals("Exception: boom", Errors.describe(e));
    }

    @Test public void tokensInMessagesAreRedacted() {
        Exception e = new Exception("GET https://h/x.m3u8?X-Plex-Token=secret failed");
        e.setStackTrace(new StackTraceElement[0]);
        assertEquals("Exception: GET https://h/x.m3u8?X-Plex-Token=<redacted> failed", Errors.describe(e));
    }
}
