package com.gmail.nossr50.runnables.backups;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDateTime;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class CleanBackupsTaskTest {
    @Rule public TemporaryFolder dir = new TemporaryFolder();
    private final LocalDateTime now = LocalDateTime.of(2026, 8, 31, 14, 0);

    @Test public void rotationLeavesUnrelatedFilesAndKeepsTheNewest() throws Exception {
        File oldest = dir.newFile("2026-08-31 01-00-00.zip");
        File newest = dir.newFile("2026-08-31 13-00-00.zip");
        File user = dir.newFile("2026-08-31 02-00-00.zip.mine");
        File invalid = dir.newFile("2026-02-31 12-00-00.zip");
        File other = dir.newFile("2026-08-31 09-00-00-personal.zip");
        assertArrayEquals(new int[]{1, 2}, CleanBackupsTask.rotate(dir.getRoot(), now, false, true, false));
        assertFalse(oldest.exists());
        assertTrue(newest.exists() && user.exists() && invalid.exists() && other.exists());
        assertArrayEquals(new int[]{0, 1}, CleanBackupsTask.rotate(dir.getRoot(), now, false, false, false));
    }

    @Test public void neverTraverseRedirectedBackups() throws Exception {
        File other = dir.newFolder();
        File zip = new File(other, "2026-08-30 14-20-23.zip");
        assertTrue(zip.createNewFile());
        File link = new File(dir.getRoot(), "backup");
        Files.createSymbolicLink(link.toPath(), other.toPath());
        assertArrayEquals(new int[]{0, 0}, CleanBackupsTask.rotate(link, now, false, false, false));
        assertTrue(zip.isFile());
    }
}
