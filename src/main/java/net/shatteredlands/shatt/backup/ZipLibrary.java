package net.shatteredlands.shatt.backup;

import com.gmail.nossr50.plugin.MCMMO;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.nio.channels.FileChannel;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipLibrary {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm-ss", Locale.ROOT);

    public static void mcMMOBackup() throws IOException {
        Path archive = backup(Paths.get(MCMMO.getMainDirectory()), LocalDateTime.now());
        MCMMO.p.debug("Backup completed: " + archive);
    }

    static synchronized Path backup(Path folder, LocalDateTime timestamp) throws IOException {
        Path root = folder.toRealPath();
        Path backups = root.resolve("backup");
        if (Files.notExists(backups, LinkOption.NOFOLLOW_LINKS)) {
            Files.createDirectory(backups);
        }
        if (!Files.isDirectory(backups, LinkOption.NOFOLLOW_LINKS)) {
            throw new IOException("Expected a local backup directory at " + backups);
        }

        Path temporary = Files.createTempFile(backups, "mcmmo-", ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(temporary, StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS);
                 ZipOutputStream zip = new ZipOutputStream(Channels.newOutputStream(channel))) {
                writeEntries(root, zip);
                zip.finish();
                zip.flush();
                channel.force(true);
            }

            // Keep filenames parseable by CleanBackupsTask, including rapid restarts.
            Path target = backups.resolve(TIMESTAMP.format(timestamp) + ".zip");
            while (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                timestamp = timestamp.plusSeconds(1);
                target = backups.resolve(TIMESTAMP.format(timestamp) + ".zip");
            }
            return Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void writeEntries(Path root, ZipOutputStream zip) throws IOException {
        // Default traversal skips symlinks. Only plugin-owned subtrees belong in backups.
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            private final byte[] buffer = new byte[8192];

            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attributes) {
                if (dir.equals(root)) return FileVisitResult.CONTINUE;
                String name = dir.getFileName().toString().toLowerCase(Locale.ROOT);
                if (name.startsWith(".") || name.equals("backup") || name.equals("backups")
                        || name.equals("recovery") || name.equals("tmp") || name.equals("temp")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                if (dir.getParent().equals(root) && !name.equals("mods")
                        && !name.equals("head-rewards") && !name.equals("locale") && !name.equals("locales")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                if (!attributes.isRegularFile()) return FileVisitResult.CONTINUE;
                Path relative = root.relativize(file);
                String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
                if (name.startsWith(".") || name.endsWith(".tmp") || name.endsWith(".temp")
                        || name.endsWith(".zip") || name.endsWith(".bak") || name.endsWith("~")) {
                    return FileVisitResult.CONTINUE;
                }
                if (relative.getNameCount() == 1) {
                    if (!name.equals("mcmmo.users") && !name.equals("credits.db") && !name.endsWith(".yml")
                            && !(name.startsWith("locale") && name.endsWith(".properties"))) {
                        return FileVisitResult.CONTINUE;
                    }
                } else if (relative.getName(0).toString().toLowerCase(Locale.ROOT).startsWith("locale")
                        && !name.endsWith(".properties")) {
                    return FileVisitResult.CONTINUE;
                }

                String path = relative.toString().replace(File.separatorChar, '/');
                if (path.indexOf('\\') >= 0 || path.indexOf(':') >= 0 || !file.toRealPath().startsWith(root)) {
                    throw new IOException("Unsafe backup entry: " + file);
                }
                // Cooldown files store their state in the modification time.
                ZipEntry entry = new ZipEntry(path);
                entry.setLastModifiedTime(attributes.lastModifiedTime());
                zip.putNextEntry(entry);
                try (InputStream input = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        zip.write(buffer, 0, count);
                    }
                }
                zip.closeEntry();
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
