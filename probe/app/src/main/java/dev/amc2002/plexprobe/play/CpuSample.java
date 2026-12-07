package dev.amc2002.plexprobe.play;

/** CPU ticks of this process (/proc/self/stat utime+stime) and of the whole machine (/proc/stat "cpu" line). */
public final class CpuSample {
    public final long procTicks;
    public final long totalTicks;

    private CpuSample(long procTicks, long totalTicks) {
        this.procTicks = procTicks;
        this.totalTicks = totalTicks;
    }

    public static CpuSample parse(String procSelfStat, String procStatCpuLine) {
        // Fields after the last ')' start at field 3 (state); utime and stime are fields 14 and 15.
        String[] f = procSelfStat.substring(procSelfStat.lastIndexOf(')') + 2).trim().split("\\s+");
        long proc = Long.parseLong(f[11]) + Long.parseLong(f[12]);
        String[] c = procStatCpuLine.trim().split("\\s+");
        long total = 0;
        for (int i = 1; i < c.length; i++) total += Long.parseLong(c[i]);
        return new CpuSample(proc, total);
    }

    /** Share of all CPU time this process used between a and b, in percent. */
    public static double percent(CpuSample a, CpuSample b) {
        long dt = b.totalTicks - a.totalTicks;
        if (dt <= 0) return 0.0;
        return 100.0 * (b.procTicks - a.procTicks) / dt;
    }
}
