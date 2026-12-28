package net.shatteredlands.shatt.backup;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.util.zip.ZipFile;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeNoException;

public class ZipLibraryTest {
    @Rule public TemporaryFolder dir = new TemporaryFolder();
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 31, 23, 59, 59);

    private Path file(Path root, String relative) throws IOException {
        Path path = root.resolve(relative);
        Files.createDirectories(path.getParent());
        return Files.write(path, relative.getBytes(StandardCharsets.UTF_8));
    }

    @Test public void includesSettingsAndRuntimeDataWithoutNestedBackups() throws IOException {
        Path root = dir.newFolder().toPath();
        String[] entries = {"config.yml", "lang.yml", "upgrades.yml", "repair.custom.yml",
                "salvage.vanilla.yml", "locale_en_US.properties", "locale/fr.properties", "mcmmo.users",
                "formula.yml", "mods/tools.default.yml", "head-rewards/head.key"};
        for (String path : entries) file(root, path);
        for (String path : new String[]{"backup/older.zip", "mods/recovery/old.users", "mods/archive.zip",
                "mods/tmp/cache", "mods/.DS_Store", "mods/.secret", "mods/cache.tmp", "locale/notes.txt",
                "logs/debug.log", "config.yml.new", "recovery/deleted.yml", "other.users", "mcmmo.users.bak",
                "flatfile/mcmmo.users", "flatfile/formula.yml"}) file(root, path);
        Path cooldown = file(root, "head-rewards/player.cooldown");
        FileTime time = FileTime.fromMillis(1700000000000L);
        Files.setLastModifiedTime(cooldown, time);
        try (ZipFile zip = new ZipFile(ZipLibrary.backup(root, NOW).toFile())) {
            assertEquals(entries.length + 1, zip.size());
            for (String name : entries) {
                assertNotNull(name, zip.getEntry(name));
                try (InputStream in = zip.getInputStream(zip.getEntry(name))) {
                    for (byte value : Files.readAllBytes(root.resolve(name))) assertEquals(value & 255, in.read());
                    assertEquals(-1, in.read());
                }
            }
            assertEquals(time, zip.getEntry("head-rewards/player.cooldown").getLastModifiedTime());
        }
    }

    @Test public void rapidRestartsPreservePreviousArchiveAndRetentionFormat() throws IOException {
        Path root = dir.newFolder().toPath();
        file(root, "config.yml");
        Path first = ZipLibrary.backup(root, NOW);
        byte[] original = Files.readAllBytes(first);
        file(root, "second.yml");
        Path second = ZipLibrary.backup(root, NOW);
        assertEquals("2026-12-31 23-59-59.zip", first.getFileName().toString());
        assertEquals("2027-01-01 00-00-00.zip", second.getFileName().toString());
        assertArrayEquals(original, Files.readAllBytes(first));
        assertEquals(2, root.resolve("backup").toFile().list().length);
    }

    @Test public void failedBackupLeavesNoPartialArchiveOrTemporaryFile() throws IOException {
        org.junit.Assume.assumeTrue(java.io.File.separatorChar == '/');
        Path root = dir.newFolder().toPath();
        file(root, "config.yml");
        Path first = ZipLibrary.backup(root, NOW);
        byte[] previous = Files.readAllBytes(first);
        file(root, "mods/unsafe\\name");
        try {
            ZipLibrary.backup(root, NOW);
            fail("Published an archive with an unsafe path");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("unsafe"));
        }
        assertArrayEquals(previous, Files.readAllBytes(first));
        assertEquals(1, root.resolve("backup").toFile().list().length);
    }

    @Test public void neverFollowsSymlinkSourcesOrBackupDirectory() throws IOException {
        Path root = dir.newFolder().toPath();
        Path other = dir.newFolder().toPath();
        Path secret = file(other, "secret.yml");
        file(root, "config.yml");
        try {
            Files.createSymbolicLink(root.resolve("mods"), other);
            Files.createSymbolicLink(root.resolve("mcmmo.users"), secret);
            Files.createSymbolicLink(root.resolve("lang.yml"), secret);
            Files.createSymbolicLink(root.resolve("backup"), other);
        } catch (UnsupportedOperationException | FileSystemException unavailable) {
            assumeNoException(unavailable);
        }
        try {
            ZipLibrary.backup(root, NOW);
            fail("Attempted to write into a linked directory");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("backup"));
        }
        assertEquals(1, other.toFile().list().length);
        Files.delete(root.resolve("backup"));
        try (ZipFile zip = new ZipFile(ZipLibrary.backup(root, NOW).toFile())) {
            assertEquals(1, zip.size());
            assertNotNull(zip.getEntry("config.yml"));
        }
    }
}
