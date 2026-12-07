package dev.amc2002.plexprobe.play;

import java.io.BufferedReader;
import java.io.FileReader;

/** Reads /proc for a CpuSample; null when /proc cannot be read. */
final class Cpu {
    private Cpu() {}

    static CpuSample sample() {
        try {
            return CpuSample.parse(firstLine("/proc/self/stat"), firstLine("/proc/stat"));
        } catch (Exception e) {
            return null;
        }
    }

    private static String firstLine(String path) throws Exception {
        try (BufferedReader r = new BufferedReader(new FileReader(path))) {
            return r.readLine();
        }
    }
}
