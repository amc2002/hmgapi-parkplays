package dev.amc2002.plexprobe.log;

/** Runs a step, turning any exception into a FAIL line so the next step can still run. */
public class StepRunner {
    private final ProbeLog log;

    public StepRunner(ProbeLog log) { this.log = log; }

    /** Runs through r, or reports a FAIL without crashing when no report is open (e.g. after process death). */
    public static String record(StepRunner r, String name, Step s) {
        if (r == null) return "FAIL no report open (restart Plex Probe)";
        return r.run(name, s);
    }

    public String run(String name, Step s) {
        String result;
        try {
            result = "PASS " + s.run();
        } catch (Throwable t) {
            result = "FAIL " + t.getClass().getSimpleName() + ": " + t.getMessage();
        }
        result = Redact.text(result);
        log.line(name, result);
        return result;
    }
}
