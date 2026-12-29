package com.gmail.nossr50.database;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.gmail.nossr50.datatypes.MobHealthbarType;

/** Validate every row before committing an upgrade. Never guess the value of a damaged field. */
final class UserRecords {
    private final Set<UUID> ids = new HashSet<>();
    private final Map<String, Boolean> names = new HashMap<>();
    private final String healthbar;

    UserRecords(String healthbar) {
        this.healthbar = healthbar;
    }

    static boolean validName(String name) {
        return name != null && !name.trim().isEmpty() && name.indexOf(':') < 0 && name.indexOf('\n') < 0
                && name.indexOf('\r') < 0 && name.indexOf('\0') < 0;
    }

    static String key(String row) throws IOException {
        String[] fields = row.split(":", -1);
        if (fields.length <= 41) throw new IOException("Cannot import an incomplete account");
        return fields[41].equalsIgnoreCase("NULL") ? "name:" + fields[0].toLowerCase(Locale.ROOT)
                : "uuid:" + fields[41].toLowerCase(Locale.ROOT);
    }

    // Reserved columns are invisible to progression, but rewriting an existing
    // account must not erase its original values or shift any later fields.
    private static final int[] RESERVED = {2, 3, 8, 11, 12, 13, 16, 19, 20, 21, 23, 26, 30, 31};

    static String merge(String[] existing, String[] replacement) throws IOException {
        if (existing.length != 43 || replacement.length != 43) throw new IOException("Invalid account layout");
        for (int index : RESERVED) replacement[index] = existing[index];
        return serialize(replacement);
    }

    static String serialize(String[] fields) {
        return String.join(":", fields) + ":";
    }

    static IOException invalid(int row, String detail) {
        return new IOException("Invalid mcmmo.users line " + row + " - " + detail);
    }

    String[] parse(String line, int row) throws IOException {
        String[] fields = (line.endsWith(":") ? line.substring(0, line.length() - 1) : line).split(":", -1);
        int count = fields.length;
        // Only lengths emitted by historical MCMMO versions can be upgraded safely.
        if (count < 33 || count > 43 || count == 35 || count == 40) {
            throw invalid(row, "unexpected field count " + count + " (expected 43 or a supported legacy record)");
        }
        if (!validName(fields[0])) throw invalid(row, "missing or invalid player name");
        if (count < 43) {
            fields = Arrays.copyOf(fields, 43);
            Arrays.fill(fields, count, 43, "0");
            if (count <= 38) fields[38] = healthbar;
            if (count <= 41) fields[41] = "NULL";
        }
        try {
            FlatfilePreferences preferences = FlatfilePreferences.decode(fields[FlatfilePreferences.COLUMN]);
            fields[FlatfilePreferences.COLUMN] = FlatfilePreferences.encode(preferences.notifications, preferences.abilities);
        } catch (IllegalArgumentException ex) {
            throw invalid(row, "invalid player preferences in column " + (FlatfilePreferences.COLUMN + 1));
        }
        if (fields[41].isEmpty() || fields[41].equalsIgnoreCase("NULL")) fields[41] = "NULL";

        for (int i = 1; i < fields.length; i++) {
            if (i == 2 || i == 3 || i == 23 || i == FlatfilePreferences.COLUMN || i == 41) continue;
            try {
                if (i == 38) MobHealthbarType.valueOf(fields[i]);
                else if (i == 37) Long.parseLong(fields[i]);
                else Integer.parseInt(fields[i]);
            } catch (IllegalArgumentException ex) {
                throw invalid(row, "invalid " + (i == 38 ? "health bar" : "number") + " in column " + (i + 1));
            }
        }
        identity(fields, row);
        return fields;
    }

    void identity(String[] fields, int row) throws IOException {
        boolean legacy = fields[41].equals("NULL");
        if (!legacy) {
            UUID uuid;
            try {
                uuid = UUID.fromString(fields[41]);
                if (!uuid.toString().equalsIgnoreCase(fields[41])) throw new IllegalArgumentException();
            } catch (IllegalArgumentException ex) {
                throw invalid(row, "invalid UUID in column 42");
            }
            if (!ids.add(uuid)) throw invalid(row, "duplicate UUID");
        }
        // A recycled name can belong to two different UUIDs, but a legacy row
        // can only be addressed by its name and must never have two owners.
        Boolean prior = names.put(fields[0].toLowerCase(Locale.ROOT), legacy);
        if (prior != null && (prior || legacy)) throw invalid(row, "ambiguous legacy player name");
    }
}
