package com.gmail.nossr50.database;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;

import com.gmail.nossr50.util.SafeFiles;

/** All mutations run under the database manager's file lock. Never edit the source in place. */
final class UserFile {
    interface Edit {
        /** Return null only for an intentional removal. */
        String apply(String line, int number) throws IOException;
    }

    private final Path path;
    private BasicFileAttributes version;

    UserFile(Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        if (Files.notExists(file)) Files.createFile(file);
        path = file.toRealPath();
        version = attributes();
    }

    private BasicFileAttributes attributes() throws IOException {
        BasicFileAttributes info = Files.readAttributes(path, BasicFileAttributes.class);
        if (!info.isRegularFile()) throw new IOException("Not a regular file: " + path);
        return info;
    }

    private void verify() throws IOException {
        BasicFileAttributes now = attributes();
        if (!Objects.equals(now.fileKey(), version.fileKey()) || now.size() != version.size()
                || !now.lastModifiedTime().equals(version.lastModifiedTime())) {
            throw new IOException(path + " changed on disk. Refusing to overwrite external changes. "
                    + "Check the file and restart the server.");
        }
    }

    BufferedReader open() throws IOException {
        verify();
        return Files.newBufferedReader(path, StandardCharsets.UTF_8);
    }

    void backup() throws IOException {
        verify();
        if (version.size() > 0) SafeFiles.backup(path);
        verify();
    }

    void rewrite(Edit edit, String append, boolean protectOriginal) throws IOException {
        rewriteAll(edit, append == null ? Collections.emptyList() : Collections.singletonList(append), protectOriginal, null);
    }

    /** Validate the final merged file before publication. Ordinary saves must never create missing users. */
    void importRows(Map<String, String> rows) throws IOException {
        UserRecords records = new UserRecords("BAR");
        // Remaining rows are appended only after the input has been completely scanned.
        rewriteAll((line, number) -> {
            String replacement = rows.remove(UserRecords.key(line));
            String result = replacement == null ? line : UserRecords.merge(line.split(":"), replacement.split(":"));
            records.parse(result, number);
            return result;
        }, rows.values(), true, records);
    }

    private void rewriteAll(Edit edit, Iterable<String> append, boolean protectOriginal, UserRecords validate) throws IOException {
        verify();
        Path temp = Files.createTempFile(path.getParent(), "mcmmo-users-", ".tmp");
        try {
            boolean changed = false;
            try (BufferedReader in = open();
                 FileOutputStream file = new FileOutputStream(temp.toFile());
                 BufferedWriter out = new BufferedWriter(new OutputStreamWriter(file, StandardCharsets.UTF_8))) {
                String line;
                int number = 0;
                while ((line = in.readLine()) != null) {
                    String updated = edit.apply(line, ++number);
                    if (!line.equals(updated)) changed = true;
                    if (updated != null) {
                        out.write(updated);
                        out.write("\r\n");
                    }
                }
                for (String extra : append) {
                    if (validate != null) validate.parse(extra, ++number);
                    out.write(extra);
                    out.write("\r\n");
                    changed = true;
                }
                if (!changed) return;
                out.flush();
                file.getChannel().force(true);
            }
            if (protectOriginal) backup();
            verify();
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            version = attributes();
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
