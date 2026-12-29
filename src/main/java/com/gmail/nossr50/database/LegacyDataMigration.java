package com.gmail.nossr50.database;

import com.gmail.nossr50.locale.LocaleLoader;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.DirectoryNotEmptyException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/** Runs before either the player database or the XP formula can create a new file. */
public final class LegacyDataMigration {
    private LegacyDataMigration() {}

    public static void migrate(Path root, Consumer<String> log) throws IOException {
        List<Path> oldFolders = new ArrayList<>();
        for (String name : new String[]{"flatfile", "FlatFileStuff"}) {
            Path path = root.resolve(name);
            if (Files.notExists(path, LinkOption.NOFOLLOW_LINKS)) continue;
            requireDirectory(path);
            oldFolders.add(path);
        }
        if (oldFolders.isEmpty()) return;

        // Preflight both files, including upgrades interrupted between the two copies.
        Path users = root.resolve("mcmmo.users");
        Path formula = root.resolve("formula.yml");
        Path usersSource = select(users, oldFolders);
        Path formulaSource = select(formula, oldFolders);
        Path recovery = root.resolve("recovery");
        if (!Files.notExists(recovery, LinkOption.NOFOLLOW_LINKS)) requireDirectory(recovery);

        publish(usersSource, users);
        publish(formulaSource, formula);
        for (Path old : oldFolders) {
            try {
                Files.delete(old); // Only succeeds for an empty directory.
            } catch (DirectoryNotEmptyException nonempty) {
                // Keep original bytes and any other old files outside the active data and ZIP rotation.
                Files.createDirectories(recovery);
                requireDirectory(recovery);
                Path archive = recovery.resolve("legacy-data-" + UUID.randomUUID());
                Files.move(old, archive, StandardCopyOption.ATOMIC_MOVE);
                log.accept(LocaleLoader.getString("Console.Database.Migrated", old, archive));
            }
        }
    }

    private static void requireDirectory(Path path) throws IOException {
        if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Expected a local directory at " + path + ". Check this path before restarting.");
        }
    }

    private static Path select(Path target, List<Path> folders) throws IOException {
        Path source = regularFile(target);
        for (Path folder : folders) {
            Path candidate = regularFile(folder.resolve(target.getFileName()));
            if (candidate == null) continue;
            if (source == null) source = candidate;
            else verifyEqual(source, candidate);
        }
        return source;
    }

    private static Path regularFile(Path file) throws IOException {
        if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) return null;
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || !Files.isReadable(file)) {
            throw new IOException("Expected a readable local file at " + file + ". Check this path before restarting.");
        }
        return file;
    }

    private static void verifyEqual(Path a, Path b) throws IOException {
        if (!com.google.common.io.Files.equal(a.toFile(), b.toFile())) {
            throw new IOException("Different copies of " + a.getFileName() + " at " + a + " and " + b
                    + ". Neither was overwritten. Keep the correct data and matching formula before restarting.");
        }
    }

    private static void publish(Path source, Path target) throws IOException {
        if (source == null || source.equals(target)) return;
        Path staged = Files.createTempFile(target.getParent(), "mcmmo-migration-", ".tmp");
        try {
            try (FileChannel out = FileChannel.open(staged, StandardOpenOption.WRITE)) {
                Files.copy(source, java.nio.channels.Channels.newOutputStream(out));
                out.force(true);
            }
            verifyEqual(source, staged);
            Files.move(staged, target); // Same directory, never replace an existing file.
        } finally {
            Files.deleteIfExists(staged);
        }
    }
}
