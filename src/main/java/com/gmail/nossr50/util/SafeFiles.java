package com.gmail.nossr50.util;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;

/** Replace only complete, flushed files. Never truncate the original on a failed save. */
public final class SafeFiles {
    private SafeFiles() {}

    public static byte[] readIfExists(Path file) throws IOException {
        try {
            return Files.readAllBytes(file);
        } catch (NoSuchFileException e) {
            if (Files.isSymbolicLink(file)) throw e;
            return null;
        }
    }

    public static void write(Path file, byte[] data) throws IOException {
        store(file, null, data, false);
    }

    public static void writeIfUnchanged(Path file, byte[] expected, byte[] data) throws IOException {
        store(file, expected, data, true);
    }

    private static void store(Path file, byte[] expected, byte[] data, boolean check) throws IOException {
        Path target = Files.isSymbolicLink(file) ? file.toRealPath() : file.toAbsolutePath();
        Path temp = Files.createTempFile(target.getParent(), target.getFileName() + "-", ".tmp");
        try {
            try (FileChannel channel = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                ByteBuffer buffer = ByteBuffer.wrap(data);
                while (buffer.hasRemaining()) channel.write(buffer);
                channel.force(true);
            }
            if (check && !Arrays.equals(readIfExists(target), expected)) {
                throw new IOException(file + " changed on disk. Refusing to overwrite it.");
            }
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /** Keep migration copies separate from the rotating shutdown ZIPs. */
    public static Path backup(Path file) throws IOException {
        Path parent = file.toAbsolutePath().getParent();
        Path recovery = parent.resolve("recovery");
        Files.createDirectories(recovery);
        Path temp = Files.createTempFile(recovery, file.getFileName() + "-", ".tmp");
        try {
            Files.copy(file, temp, StandardCopyOption.REPLACE_EXISTING);
            try (FileChannel output = FileChannel.open(temp, StandardOpenOption.WRITE)) {
                output.force(true);
            }
            String name = temp.getFileName().toString();
            return Files.move(temp, recovery.resolve(name.substring(0, name.length() - 4) + ".bak"));
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
