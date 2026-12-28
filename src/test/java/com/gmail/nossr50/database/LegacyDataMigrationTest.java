package com.gmail.nossr50.database;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class LegacyDataMigrationTest {
    @Rule public TemporaryFolder directory = new TemporaryFolder();
    private final byte[] records = "One:123\r\nTwo:456\r\n".getBytes(StandardCharsets.UTF_8);
    private final byte[] formula = "Previous_Formula: EXPONENTIAL\n".getBytes(StandardCharsets.UTF_8);

    private void migrate(Path root) throws IOException {
        LegacyDataMigration.migrate(root, message -> {});
    }

    private void refused(Path root, String file) throws IOException {
        try {
            migrate(root);
            fail("Expected migration to stop for " + file);
        } catch (IOException expected) {
            assertTrue(expected.toString(), expected.getMessage().contains(file));
        }
    }

    @Test public void cleanStartsAndEmptyDirectoriesDoNotCreateStorageFolders() throws IOException {
        Path root = directory.getRoot().toPath();
        migrate(root);
        Files.createDirectory(root.resolve("flatfile"));
        Files.createDirectory(root.resolve("FlatFileStuff"));
        migrate(root);
        try (Stream<Path> paths = Files.list(root)) {
            assertEquals(0, paths.count());
        }
    }

    @Test public void upgradesBothLegacyNamesAndPreservesTheOriginalDirectoryOnce() throws IOException {
        for (String name : new String[]{"flatfile", "FlatFileStuff"}) {
            Path root = directory.newFolder().toPath();
            Path old = Files.createDirectory(root.resolve(name));
            Files.write(old.resolve("mcmmo.users"), records);
            Files.write(old.resolve("formula.yml"), formula);
            Files.write(old.resolve("other-file"), new byte[]{7});
            migrate(root);
            migrate(root);
            assertFalse(Files.exists(old));
            assertArrayEquals(records, Files.readAllBytes(root.resolve("mcmmo.users")));
            assertArrayEquals(formula, Files.readAllBytes(root.resolve("formula.yml")));
            try (Stream<Path> paths = Files.list(root.resolve("recovery"))) {
                Path[] copies = paths.toArray(Path[]::new);
                assertEquals(1, copies.length);
                assertArrayEquals(records, Files.readAllBytes(copies[0].resolve("mcmmo.users")));
                assertArrayEquals(formula, Files.readAllBytes(copies[0].resolve("formula.yml")));
                assertArrayEquals(new byte[]{7}, Files.readAllBytes(copies[0].resolve("other-file")));
            }
        }
    }

    @Test public void resumesAfterOneFileWasAlreadyCopied() throws IOException {
        Path root = directory.getRoot().toPath();
        Path old = Files.createDirectory(root.resolve("flatfile"));
        Files.write(old.resolve("mcmmo.users"), records);
        Files.write(root.resolve("mcmmo.users"), records);
        Files.write(old.resolve("formula.yml"), formula);
        migrate(root);
        assertFalse(Files.exists(old));
        assertArrayEquals(records, Files.readAllBytes(root.resolve("mcmmo.users")));
        assertArrayEquals(formula, Files.readAllBytes(root.resolve("formula.yml")));
    }

    @Test public void conflictInEitherFileStopsBeforePublishingTheOther() throws IOException {
        for (String name : new String[]{"mcmmo.users", "formula.yml"}) {
            Path root = directory.newFolder().toPath();
            Path old = Files.createDirectory(root.resolve("flatfile"));
            Files.write(old.resolve("mcmmo.users"), records);
            Files.write(old.resolve("formula.yml"), formula);
            byte[] different = Files.readAllBytes(old.resolve(name));
            different[0]++;
            Files.write(root.resolve(name), different);
            refused(root, name);
            assertArrayEquals(different, Files.readAllBytes(root.resolve(name)));
            assertArrayEquals(records, Files.readAllBytes(old.resolve("mcmmo.users")));
            assertArrayEquals(formula, Files.readAllBytes(old.resolve("formula.yml")));
            assertFalse(Files.exists(root.resolve(name.equals("mcmmo.users") ? "formula.yml" : "mcmmo.users")));
            assertFalse(Files.exists(root.resolve("recovery")));
        }
    }

    @Test public void conflictingOlderFolderCannotBeSilentlyIgnored() throws IOException {
        Path root = directory.getRoot().toPath();
        Files.write(Files.createDirectory(root.resolve("flatfile")).resolve("mcmmo.users"), records);
        Files.write(Files.createDirectory(root.resolve("FlatFileStuff")).resolve("mcmmo.users"), new byte[0]);
        refused(root, "mcmmo.users");
        assertFalse(Files.exists(root.resolve("mcmmo.users")));
    }

    @Test public void invalidRecoveryDirectoryDoesNotConsumeTheOriginal() throws IOException {
        Path root = directory.getRoot().toPath();
        Path old = Files.createDirectory(root.resolve("flatfile"));
        Files.write(old.resolve("mcmmo.users"), records);
        Files.createFile(root.resolve("recovery"));
        refused(root, "recovery");
        assertArrayEquals(records, Files.readAllBytes(old.resolve("mcmmo.users")));
        assertFalse(Files.exists(root.resolve("mcmmo.users")));
    }

    @Test public void linksCannotRedirectMigration() throws IOException {
        Path root = directory.newFolder().toPath();
        Path other = directory.newFolder().toPath();
        Files.write(other.resolve("mcmmo.users"), records);
        Path old = root.resolve("flatfile");
        try {
            Files.createSymbolicLink(old, other);
        } catch (UnsupportedOperationException | IOException unavailable) {
            org.junit.Assume.assumeNoException(unavailable);
        }
        refused(root, "flatfile");
        Files.delete(old);
        Files.createDirectory(old);
        Files.createSymbolicLink(old.resolve("mcmmo.users"), other.resolve("missing"));
        refused(root, "mcmmo.users");
        assertArrayEquals(records, Files.readAllBytes(other.resolve("mcmmo.users")));
        assertFalse(Files.exists(root.resolve("mcmmo.users")));
    }
}
