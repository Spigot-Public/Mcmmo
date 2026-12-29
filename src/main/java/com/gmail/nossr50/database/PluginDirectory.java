package com.gmail.nossr50.database;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.FileVisitResult;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;

/** Move the old data directory before any configuration or database files are created. */
public final class PluginDirectory {
    private static final String LEGACY = "mcMMO";

    private PluginDirectory() {}

    public static void migrate(Path current) throws IOException {
        if (current.getFileName() == null || !"MCMMO".equals(current.getFileName().toString())) return;
        current = current.toAbsolutePath();
        Path parent = current.getParent();
        if (Files.notExists(parent, LinkOption.NOFOLLOW_LINKS)) return;
        requireDirectory(parent);
        Path legacy = parent.resolve(LEGACY);
        boolean present = !Files.notExists(current, LinkOption.NOFOLLOW_LINKS);
        if (present) requireDirectory(current);
        if (Files.notExists(legacy, LinkOption.NOFOLLOW_LINKS)) return;
        requireDirectory(legacy);

        if (present && Files.isSameFile(legacy, current)) {
            // Case-insensitive volumes resolve both spellings even after the rename.
            // Check the actual directory entry so restarts do not rename it again.
            try (DirectoryStream<Path> entries = Files.newDirectoryStream(parent)) {
                for (Path entry : entries) {
                    if (LEGACY.equals(entry.getFileName().toString())) {
                        checkContents(legacy);
                        // An ordinary move may silently skip a change of case. Both names
                        // already refer to this directory, so there is no second tree to replace.
                        Files.move(legacy, current, StandardCopyOption.ATOMIC_MOVE);
                        break;
                    }
                }
            }
            return;
        }

        moveDistinct(legacy, current);
    }

    static void moveDistinct(Path legacy, Path current) throws IOException {
        checkContents(legacy);
        if (!Files.notExists(current, LinkOption.NOFOLLOW_LINKS)) {
            if (empty(legacy)) {
                Files.delete(legacy);
                return;
            }
            if (!empty(current)) {
                throw new IOException("Both " + legacy + " and " + current
                        + " contain data. Back up both and choose the correct MCMMO folder before restarting.");
            }
            Files.delete(current); // Only succeeds while the directory is still empty.
        }
        Files.move(legacy, current); // Never merge or replace a separate data directory.
    }

    private static boolean empty(Path directory) throws IOException {
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(directory)) {
            return !entries.iterator().hasNext();
        }
    }

    private static void requireDirectory(Path path) throws IOException {
        if (!Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Expected a local directory at " + path + ". Check this path before restarting.");
        }
    }

    private static void checkContents(Path legacy) throws IOException {
        // Never follow links into a different plugin, server or backup.
        Files.walkFileTree(legacy, new SimpleFileVisitor<Path>() {
            @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                if (attributes.isSymbolicLink()) {
                    throw new IOException("Cannot migrate a linked file or directory at " + file);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
