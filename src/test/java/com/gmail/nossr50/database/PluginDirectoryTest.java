package com.gmail.nossr50.database;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class PluginDirectoryTest {
    @Rule public TemporaryFolder directory = new TemporaryFolder();

    private Path root() {
        return directory.getRoot().toPath();
    }

    @Test public void cleanStartDoesNotWriteAndCustomLocationsStayUntouched() throws IOException {
        Path current = root().resolve("MCMMO");
        PluginDirectory.migrate(current);
        assertFalse(Files.exists(current));
        Path old = Files.createDirectory(root().resolve("mcMMO"));
        Files.createFile(old.resolve("config.yml"));
        PluginDirectory.migrate(root().resolve("Custom"));
        assertTrue(Files.exists(old.resolve("config.yml")));
        assertFalse(Files.exists(root().resolve("Custom")));
    }

    @Test public void movesAllDataAndRestartsWithOneCanonicalEntry() throws IOException {
        Path old = Files.createDirectory(root().resolve("mcMMO"));
        Path current = root().resolve("MCMMO");
        byte[] bytes = {0, -1, 13, 10};
        Files.write(old.resolve("mcmmo.users"), bytes);
        Files.write(Files.createDirectories(old.resolve("custom/subfolder")).resolve("data.bin"), bytes);
        PluginDirectory.migrate(current);
        PluginDirectory.migrate(current);
        try (Stream<Path> entries = Files.list(root())) {
            assertArrayEquals(new String[]{"MCMMO"}, entries.map(p -> p.getFileName().toString()).toArray(String[]::new));
        }
        assertArrayEquals(bytes, Files.readAllBytes(current.resolve("mcmmo.users")));
        assertArrayEquals(bytes, Files.readAllBytes(current.resolve("custom/subfolder/data.bin")));
    }

    // Exercise distinct siblings even on a case-insensitive developer machine.
    @Test public void twoPopulatedFoldersAreNeverMergedEvenForDifferentFiles() throws IOException {
        Path old = Files.createDirectory(root().resolve("previous"));
        Path current = Files.createDirectory(root().resolve("MCMMO"));
        Files.write(old.resolve("mcmmo.users"), new byte[]{1});
        Files.write(current.resolve("config.yml"), new byte[]{2});
        try {
            PluginDirectory.moveDistinct(old, current);
            fail("Must not choose between two populated data folders");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("Both"));
        }
        assertArrayEquals(new byte[]{1}, Files.readAllBytes(old.resolve("mcmmo.users")));
        assertArrayEquals(new byte[]{2}, Files.readAllBytes(current.resolve("config.yml")));
        assertFalse(Files.exists(current.resolve("mcmmo.users")));
    }

    @Test public void onlyEmptySiblingsCanBeDiscarded() throws IOException {
        Path old = Files.createDirectory(root().resolve("previous"));
        Path current = Files.createDirectory(root().resolve("MCMMO"));
        Files.write(old.resolve("config.yml"), new byte[]{1});
        PluginDirectory.moveDistinct(old, current);
        assertFalse(Files.exists(old));
        Files.createDirectory(old);
        PluginDirectory.moveDistinct(old, current);
        assertFalse(Files.exists(old));
        assertArrayEquals(new byte[]{1}, Files.readAllBytes(current.resolve("config.yml")));
    }

    @Test public void refusesRegularFilesAtEitherDirectoryName() throws IOException {
        for (String name : new String[]{"mcMMO", "MCMMO"}) {
            Path root = directory.newFolder().toPath();
            Path file = Files.write(root.resolve(name), new byte[]{3});
            refused(root.resolve("MCMMO"));
            assertArrayEquals(new byte[]{3}, Files.readAllBytes(file));
        }
    }

    @Test public void refusesFolderAndNestedLinksWithoutFollowingThem() throws IOException {
        Path outside = directory.newFolder().toPath();
        Path file = Files.write(outside.resolve("mcmmo.users"), new byte[]{3});
        for (String name : new String[]{"mcMMO", "MCMMO", "mcMMO/custom/link"}) {
            Path root = directory.newFolder().toPath();
            Path link = root.resolve(name);
            Files.createDirectories(link.getParent());
            try {
                Files.createSymbolicLink(link, outside);
            } catch (UnsupportedOperationException | IOException unsupported) {
                Assume.assumeNoException(unsupported);
            }
            try {
                refused(root.resolve("MCMMO"));
                assertTrue(Files.isSymbolicLink(link));
                assertArrayEquals(new byte[]{3}, Files.readAllBytes(file));
            } finally {
                Files.deleteIfExists(link);
            }
        }
    }

    private static void refused(Path path) throws IOException {
        try {
            PluginDirectory.migrate(path);
            fail("Expected an unsafe data folder to be rejected");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains(path.getParent().toString()));
        }
    }
}
