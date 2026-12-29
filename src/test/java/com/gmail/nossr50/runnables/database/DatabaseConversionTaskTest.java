package com.gmail.nossr50.runnables.database;

import com.gmail.nossr50.database.DatabaseManager;
import com.gmail.nossr50.datatypes.database.DatabaseType;
import com.gmail.nossr50.datatypes.database.PlayerStat;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.SkillType;
import java.util.UUID;
import java.util.Map;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.*;

public class DatabaseConversionTaskTest {
    private final List<String> calls = new ArrayList<>();

    private DatabaseManager mock(RuntimeException conversion, RuntimeException close) {
        // A JDK proxy initializes DatabaseManager.PURGE_TIME and thus requires a running Bukkit server.
        return new DatabaseManager() {
            public void convertUsers(DatabaseManager destination) {
                calls.add("convertUsers");
                if (conversion != null) throw conversion;
            }
            public void onDisable() {
                calls.add("onDisable");
                if (close != null) throw close;
            }
            public void purgePowerlessUsers() { throw new AssertionError(); }
            public void purgeOldUsers() { throw new AssertionError(); }
            public boolean removeUser(String name) { throw new AssertionError(); }
            public boolean saveUser(PlayerProfile profile) { throw new AssertionError(); }
            public List<PlayerStat> readLeaderboard(SkillType skill, int page, int size) { throw new AssertionError(); }
            public Map<SkillType, Integer> readRank(String name) { throw new AssertionError(); }
            public void newUser(String name, UUID uuid) { throw new AssertionError(); }
            public PlayerProfile loadPlayerProfile(String name, boolean create) { throw new AssertionError(); }
            public PlayerProfile loadPlayerProfile(UUID id) { throw new AssertionError(); }
            public PlayerProfile loadPlayerProfile(String name, UUID id, boolean create) { throw new AssertionError(); }
            public List<String> getStoredUsers() { throw new AssertionError(); }
            public boolean saveUserUUID(String name, UUID id) { throw new AssertionError(); }
            public boolean saveUserUUIDs(Map<String, UUID> uuids) { throw new AssertionError(); }
            public DatabaseType getDatabaseType() { throw new AssertionError(); }
        };
    }

    @Test public void closesOnlyTheTemporarySourceAndDoesNotRepeatConversion() {
        DatabaseConversionTask task = new DatabaseConversionTask(mock(null, null), null, "sql", "flatfile");
        assertNull(task.importAndClose(mock(null, null)));
        assertNotNull(task.importAndClose(mock(null, null)));
        assertEquals(Arrays.asList("convertUsers", "onDisable"), calls);
    }

    @Test public void conversionAndPoolFailuresRetainOriginalCause() {
        RuntimeException conversion = new IllegalStateException("conversion");
        RuntimeException close = new IllegalStateException("close");
        DatabaseConversionTask task = new DatabaseConversionTask(mock(conversion, close), null, "sql", "flatfile");
        assertSame(conversion, task.importAndClose(mock(null, null)));
        assertArrayEquals(new Throwable[] {close}, conversion.getSuppressed());
        assertEquals(Arrays.asList("convertUsers", "onDisable"), calls);
    }
}
