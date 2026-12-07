package dev.amc2002.plexprobe.plex;

/** Transcode quality: resolution and bitrate are set separately (the tester prefers lower resolution at a healthy bitrate). */
public enum Preset {
    P720_4000("1280x720", 4000, 100),
    P480_2500("720x480", 2500, 100);

    public final String resolution;
    public final int kbps;
    public final int quality;

    Preset(String resolution, int kbps, int quality) {
        this.resolution = resolution;
        this.kbps = kbps;
        this.quality = quality;
    }
}
