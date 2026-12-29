package com.gmail.nossr50.datatypes.player;

import com.gmail.nossr50.datatypes.MobHealthbarType;
import java.util.Collections;
import java.util.UUID;
import org.junit.Test;
import static org.junit.Assert.*;

public class PendingProfileSavesTest {
    private static class Profile extends PlayerProfile {
        private int writes;
        private boolean fail;
        Profile(String name) {
            super(name, UUID.randomUUID(), Collections.emptyMap(), Collections.emptyMap(),
                    Collections.emptyMap(), MobHealthbarType.BAR, 0);
        }
        @Override public synchronized boolean saveChecked() {
            writes++;
            if (!fail) PendingProfileSaves.complete(this);
            return !fail;
        }
    }

    @Test public void rapidReconnectAndOfflineCommandsSeeThePriorWrite() {
        Profile first = new Profile("First");
        Profile second = new Profile("Second");
        PendingProfileSaves.queue(first);
        PendingProfileSaves.queue(first);
        PendingProfileSaves.queue(second);
        assertTrue(PendingProfileSaves.flush("Renamed", first.getUniqueId()));
        assertEquals(1, first.writes);
        assertEquals(0, second.writes);
        assertTrue(PendingProfileSaves.flush("sEcOnD", null));
        assertEquals(1, second.writes);
        assertTrue(PendingProfileSaves.flushAll());
        assertEquals(1, first.writes);
        assertEquals(1, second.writes);
    }

    @Test public void transientFailureBlocksStaleReloadAndRetriesOnShutdown() {
        Profile first = new Profile("First");
        Profile second = new Profile("Second");
        PendingProfileSaves.queue(first);
        PendingProfileSaves.queue(second);
        first.fail = true;
        assertFalse(PendingProfileSaves.flushAll());
        assertEquals(1, second.writes);
        first.fail = false;
        assertTrue(PendingProfileSaves.flushAll());
        assertEquals(2, first.writes);
        assertEquals(1, second.writes);
    }
}
