package com.gmail.nossr50.database;

import com.gmail.nossr50.datatypes.player.PendingProfileSaves;
import java.lang.reflect.Proxy;
import java.sql.PreparedStatement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class PurgeProtectionTest {
    @Test public void protectsCurrentIdentityAndLegacyNameUntilDisconnect() {
        UUID uuid = UUID.randomUUID();
        PendingProfileSaves.connected(uuid, "Alice");
        try {
            PurgeProtection guard = PurgeProtection.snapshot();
            assertTrue(guard.contains("aLIce", "NULL"));
            assertTrue(guard.contains("OldName", uuid.toString()));
            assertFalse(guard.contains("Somebody", UUID.randomUUID().toString()));
        } finally {
            PendingProfileSaves.disconnected(uuid);
        }
        assertFalse(PurgeProtection.snapshot().contains("Alice", uuid.toString()));
    }

    @Test public void sqlParametersMatchTheSameNamesAndUuids() throws Exception {
        UUID uuid = UUID.randomUUID();
        PurgeProtection guard = new PurgeProtection();
        assertEquals("", guard.sqlExclusion());
        guard.add("Alice", uuid);
        guard.add("ALICE", uuid);
        guard.add("Bob", null);
        List<String> values = new ArrayList<>();
        PreparedStatement sql = (PreparedStatement) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {PreparedStatement.class}, (proxy, method, args) -> {
                    assertEquals("setString", method.getName());
                    assertEquals(values.size() + 1, args[0]);
                    values.add((String) args[1]);
                    return null;
                });
        guard.bind(sql);
        assertEquals(Arrays.asList("alice", "bob", uuid.toString()), values);
        assertEquals(" AND LOWER(u.user) NOT IN (?,?) AND (u.uuid IS NULL OR LOWER(u.uuid) NOT IN (?))",
                guard.sqlExclusion());
    }
}
