package com.gmail.nossr50.database;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class UserFileTest {
    @Rule public TemporaryFolder directory = new TemporaryFolder();

    private Path path() throws IOException {
        return directory.getRoot().toPath().resolve("mcmmo.users");
    }

    private String[] row() {
        String[] fields = new String[43];
        Arrays.fill(fields, "0");
        fields[0] = "Example";
        fields[2] = fields[3] = fields[23] = fields[33] = "";
        fields[1] = "714";
        fields[4] = "2189";
        fields[37] = "1610123456";
        fields[38] = "BAR";
        fields[41] = UUID.randomUUID().toString();
        return fields;
    }

    @Test public void acceptsKnownLegacyVersionsWithoutChangingXp() throws Exception {
        for (int size : new int[]{33, 34, 36, 37, 38, 39, 41, 42, 43}) {
            String[] original = row();
            String[] fields = new UserRecords("HEARTS").parse(UserRecords.serialize(Arrays.copyOf(original, size)), 1);
            assertEquals(43, fields.length);
            assertEquals("", fields[FlatfilePreferences.COLUMN]);
            assertEquals("714", fields[1]);
            assertEquals("2189", fields[4]);
            assertEquals(size > 38 ? "BAR" : "HEARTS", fields[38]);
            assertEquals(size > 41 ? original[41] : "NULL", fields[41]);
        }
    }

    @Test public void preferencesSurviveValidationWithAllOtherFieldsIntact() throws Exception {
        Boolean[] settings = {null, false, true};
        for (Boolean notifications : settings) {
            for (Boolean abilities : settings) {
                String[] original = row();
                original[32] = "12345678";
                original[34] = "317";
                original[42] = "4";
                original[FlatfilePreferences.COLUMN] = FlatfilePreferences.encode(notifications, abilities);
                String[] loaded = new UserRecords("BAR").parse(UserRecords.serialize(original), 1);
                assertArrayEquals(original, loaded);
                FlatfilePreferences preferences = FlatfilePreferences.decode(loaded[FlatfilePreferences.COLUMN]);
                assertEquals(notifications, preferences.notifications);
                assertEquals(abilities, preferences.abilities);
            }
        }
    }

    @Test public void oldHudNamesNeverSelectAPlayerPreference() throws Exception {
        for (String hud : new String[]{"", "0", "1", "STANDARD", "RETRO", "DISABLED"}) {
            String[] original = row();
            original[33] = hud;
            String[] loaded = new UserRecords("HEARTS").parse(UserRecords.serialize(original), 2);
            assertEquals("", loaded[33]);
            assertNull(FlatfilePreferences.decode(loaded[33]).notifications);
            assertNull(FlatfilePreferences.decode(loaded[33]).abilities);
        }
    }

    @Test public void invalidPreferenceCannotPublishAPartialUpgrade() throws Exception {
        Path file = path();
        String[] damaged = row();
        damaged[0] = "Broken";
        for (String value : new String[]{"prefs=", "prefs=1", "prefs=10-", "prefs=2-", "prefs=-x"}) {
            damaged[33] = value;
            byte[] before = (UserRecords.serialize(Arrays.copyOf(row(), 33)) + "\n"
                    + UserRecords.serialize(damaged) + "\n").getBytes(StandardCharsets.UTF_8);
            Files.write(file, before);
            UserRecords checks = new UserRecords("BAR");
            try {
                new UserFile(file).rewrite((line, index) -> UserRecords.serialize(checks.parse(line, index)), null, true);
                fail("Accepted invalid preferences " + value);
            } catch (IOException expected) {
                assertTrue(expected.getMessage().contains("line 2"));
                assertTrue(expected.getMessage().contains("preferences"));
            }
            assertArrayEquals(before, Files.readAllBytes(file));
        }
    }

    @Test public void malformedRecordsDoNotBecomeZeroes() throws Exception {
        for (int column : new int[]{0, 1, 4, 9, 37, 38, 41, 42}) {
            String[] fields = row();
            fields[column] = column == 0 ? "" : "bad";
            try {
                new UserRecords("HEARTS").parse(UserRecords.serialize(fields), 12);
                fail("Accepted column " + column);
            } catch (IOException expected) {
                assertTrue(expected.getMessage().contains("line 12"));
            }
        }
    }

    @Test public void distinguishRecycledNamesFromAmbiguousRecords() throws Exception {
        UserRecords checks = new UserRecords("BAR");
        String[] first = row();
        checks.identity(first, 1);
        checks.identity(row(), 2);
        first[0] = "Renamed";
        try {
            checks.identity(first, 3);
            fail("Duplicate UUID");
        } catch (IOException e) {
            assertTrue(e.getMessage().contains("duplicate UUID"));
        }
        String[] legacy = row();
        legacy[41] = "NULL";
        try {
            checks.identity(legacy, 4);
            fail("Ambiguous name");
        } catch (IOException e) {
            assertTrue(e.getMessage().contains("ambiguous"));
        }
    }

    @Test public void legacyMigrationPreservesExactBackupAndNoopDoesNotRewrite() throws Exception {
        Path file = path();
        byte[] before = (UserRecords.serialize(Arrays.copyOf(row(), 36)) + "\n").getBytes(StandardCharsets.UTF_8);
        Files.write(file, before);
        UserFile store = new UserFile(file);
        UserRecords checks = new UserRecords("BAR");
        store.rewrite((line, index) -> UserRecords.serialize(checks.parse(line, index)), null, true);
        assertFalse(Arrays.equals(before, Files.readAllBytes(file)));
        byte[] migrated = Files.readAllBytes(file);
        store.rewrite((line, index) -> line, null, true);
        assertArrayEquals(migrated, Files.readAllBytes(file));
        try (Stream<Path> stream = Files.list(directory.getRoot().toPath().resolve("recovery"))) {
            Path[] copies = stream.toArray(Path[]::new);
            assertEquals(1, copies.length);
            assertArrayEquals(before, Files.readAllBytes(copies[0]));
        }
    }

    @Test public void damagedLateRowCannotPublishPartialMigration() throws Exception {
        Path file = path();
        byte[] before = (UserRecords.serialize(Arrays.copyOf(row(), 33)) + "\nShort:2:\n").getBytes(StandardCharsets.UTF_8);
        Files.write(file, before);
        UserFile store = new UserFile(file);
        UserRecords checks = new UserRecords("BAR");
        try {
            store.rewrite((line, index) -> UserRecords.serialize(checks.parse(line, index)), null, true);
            fail("Damaged row accepted");
        } catch (IOException e) {
            assertTrue(e.getMessage().contains("line 2"));
        }
        assertArrayEquals(before, Files.readAllBytes(file));
        try (Stream<Path> files = Files.list(file.getParent())) {
            assertEquals(1L, files.count());
        }
    }

    @Test public void externalEditSurvivesSave() throws Exception {
        Path file = path();
        Files.write(file, UserRecords.serialize(row()).getBytes(StandardCharsets.UTF_8));
        UserFile store = new UserFile(file);
        byte[] newer = "external change".getBytes(StandardCharsets.UTF_8);
        try {
            store.rewrite((line, number) -> {
                Files.write(file, newer);
                return null;
            }, null, false);
            fail("Concurrent edit lost");
        } catch (IOException e) {
            assertTrue(e.getMessage().contains("changed on disk"));
        }
        assertArrayEquals(newer, Files.readAllBytes(file));
    }

    @Test public void conversionReplacesByUuidAndAppendsMissingAccountsOnce() throws Exception {
        String[] alice = row();
        String[] bob = row();
        bob[0] = "Bob";
        String[] carol = row();
        carol[0] = "Carol";
        Path file = path();
        Files.write(file, Arrays.asList(UserRecords.serialize(alice), UserRecords.serialize(bob)), StandardCharsets.UTF_8);
        UserFile store = new UserFile(file);
        alice[0] = "Renamed";
        alice[1] = "132";
        Map<String, String> changes = new LinkedHashMap<>();
        for (String[] data : Arrays.asList(alice, carol)) {
            String record = UserRecords.serialize(data);
            changes.put(UserRecords.key(record), record);
        }
        store.importRows(changes);
        assertEquals(Arrays.asList(UserRecords.serialize(alice), UserRecords.serialize(bob),
                UserRecords.serialize(carol)), Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    @Test public void rejectedLateImportCannotOverwriteExistingAccounts() throws Exception {
        String[] first = row();
        Path file = path();
        Files.write(file, UserRecords.serialize(first).getBytes(StandardCharsets.UTF_8));
        UserFile store = new UserFile(file);
        byte[] before = Files.readAllBytes(file);
        Map<String, String> changes = new LinkedHashMap<>();
        first[1] = "1999";
        String update = UserRecords.serialize(first);
        changes.put(UserRecords.key(update), update);
        String[] conflicting = row();
        conflicting[41] = "NULL";
        String extra = UserRecords.serialize(conflicting);
        changes.put(UserRecords.key(extra), extra);
        try {
            store.importRows(changes);
            fail("Expected ambiguous legacy collision");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("ambiguous"));
        }
        assertArrayEquals(before, Files.readAllBytes(file));
    }
}
