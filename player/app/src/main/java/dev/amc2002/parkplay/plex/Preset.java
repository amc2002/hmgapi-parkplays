package dev.amc2002.parkplay.plex;

/**
 * Transcode quality. Resolution and bitrate are set separately: the tester prefers a lower resolution at a healthy
 * bitrate over a higher resolution at a starved one.
 */
public enum Preset {
    P720_HIGH("1280x720", 4000, 100, "720p high"),
    P720_STD("1280x720", 2500, 100, "720p standard"),
    P480_HIGH("720x480", 2500, 100, "480p high"),
    P480_STD("720x480", 1500, 100, "480p standard");

    public final String resolution;
    public final int kbps;
    public final int quality;
    public final String label;

    Preset(String resolution, int kbps, int quality, String label) {
        this.resolution = resolution;
        this.kbps = kbps;
        this.quality = quality;
        this.label = label;
    }
}
