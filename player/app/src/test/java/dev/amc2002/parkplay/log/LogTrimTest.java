package dev.amc2002.parkplay.log;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class LogTrimTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** Ten 100-byte lines: "line N" padded with '.' to 99 bytes, then '\n'. */
    private File tenLines() throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 10; i++) {
            StringBuilder l = new StringBuilder("line " + i);
            while (l.length() < 99) l.append('.');
            sb.append(l).append('\n');
        }
        File f = tmp.newFile("player-log.txt");
        Files.write(f.toPath(), sb.toString().getBytes(StandardCharsets.US_ASCII));
        return f;
    }

    @Test public void keepsTheLastWholeLinesWithinTheLimit() throws Exception {
        File f = tenLines();
        LogTrim.trim(f, 350);
        String s = new String(Files.readAllBytes(f.toPath()), StandardCharsets.US_ASCII);
        assertEquals(300, s.length()); // 3 whole lines fit in 350 bytes
        assertTrue(s.startsWith("line 7"));
        assertTrue(s.endsWith(".\n"));
    }

    @Test public void smallFileIsLeftAlone() throws Exception {
        File f = tenLines();
        LogTrim.trim(f, 5000);
        assertEquals(1000, f.length());
    }

    @Test public void missingFileIsFine() throws Exception {
        LogTrim.trim(new File(tmp.getRoot(), "none.txt"), 100);
    }
}
