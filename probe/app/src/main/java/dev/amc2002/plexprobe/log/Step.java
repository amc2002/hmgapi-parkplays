package dev.amc2002.plexprobe.log;

/** One probe measurement; returns a short result text, or throws to report a failure. */
public interface Step {
    String run() throws Exception;
}
