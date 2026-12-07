package dev.amc2002.parkplay.log;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;

/** Keeps a log file small: only the last whole lines that fit in maxBytes. */
public final class LogTrim {
    private LogTrim() {}

    public static void trim(File f, long maxBytes) throws IOException {
        if (!f.exists() || f.length() <= maxBytes) return;
        byte[] tail = new byte[(int) maxBytes];
        RandomAccessFile r = new RandomAccessFile(f, "r");
        try {
            r.seek(f.length() - maxBytes);
            r.readFully(tail);
        } finally {
            r.close();
        }
        int start = 0;
        while (start < tail.length && tail[start] != '\n') start++;
        start = Math.min(start + 1, tail.length); // first byte after the first newline: a line start
        FileOutputStream out = new FileOutputStream(f, false);
        try {
            out.write(tail, start, tail.length - start);
        } finally {
            out.close();
        }
    }
}
