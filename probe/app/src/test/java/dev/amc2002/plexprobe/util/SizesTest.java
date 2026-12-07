package dev.amc2002.plexprobe.util;

import static org.junit.Assert.assertEquals;

import java.io.File;
import java.nio.file.Files;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SizesTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test public void countsFilesInSubfolders() throws Exception {
        File d = tmp.newFolder();
        Files.write(new File(d, "a").toPath(), new byte[1000]);
        File sub = new File(d, "s");
        sub.mkdir();
        Files.write(new File(sub, "b").toPath(), new byte[24]);
        assertEquals(1024, Sizes.dirBytes(d));
    }

    @Test public void missingFolderIsZero() throws Exception {
        assertEquals(0, Sizes.dirBytes(new File(tmp.getRoot(), "missing")));
    }

    @Test public void plainFileCountsItself() throws Exception {
        File f = tmp.newFile();
        Files.write(f.toPath(), new byte[7]);
        assertEquals(7, Sizes.dirBytes(f));
    }
}
