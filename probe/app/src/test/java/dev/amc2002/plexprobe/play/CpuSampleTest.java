package dev.amc2002.plexprobe.play;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class CpuSampleTest {
    private static final String STAT_A = "1 (x) S 0 0 0 0 0 0 0 0 0 0 100 50 0 0";
    private static final String STAT_B = "1 (x) S 0 0 0 0 0 0 0 0 0 0 200 100 0 0";
    private static final String CPU_A = "cpu  1000 0 1000 8000 0 0 0 0 0 0";
    private static final String CPU_B = "cpu  1500 0 1500 9000 0 0 0 0 0 0";

    @Test public void readsProcessAndTotalTicks() {
        CpuSample a = CpuSample.parse(STAT_A, CPU_A);
        assertEquals(150, a.procTicks);
        assertEquals(10000, a.totalTicks);
    }

    @Test public void percentOfAllCpuTime() {
        assertEquals(7.5, CpuSample.percent(CpuSample.parse(STAT_A, CPU_A), CpuSample.parse(STAT_B, CPU_B)), 0.001);
    }

    @Test public void processNameWithSpacesAndParens() {
        // Field 2 is "(name)" and may contain spaces and ')'; fields are counted after the last ')'.
        CpuSample a = CpuSample.parse("1 (dev.amc2002 (x) y) S 0 0 0 0 0 0 0 0 0 0 7 3 0 0", CPU_A);
        assertEquals(10, a.procTicks);
    }

    @Test public void noElapsedTimeIsZeroPercent() {
        CpuSample a = CpuSample.parse(STAT_A, CPU_A);
        assertEquals(0.0, CpuSample.percent(a, a), 0.001);
    }
}
