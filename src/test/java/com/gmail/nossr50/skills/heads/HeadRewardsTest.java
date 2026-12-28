package com.gmail.nossr50.skills.heads;

import static org.junit.Assert.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class HeadRewardsTest {
    @Rule public TemporaryFolder temp = new TemporaryFolder();

    @Test public void rounding() {
        assertEquals(0, HeadRewards.reward(6, 15));
        assertEquals(1, HeadRewards.reward(7, 15));
        assertEquals(2400, HeadRewards.reward(16000, 15));
        assertEquals(2700, HeadRewards.reward(18000, 15));
    }

    @Test public void signedAcrossRestart() throws Exception {
        Path directory = temp.newFolder().toPath();
        UUID victim = UUID.randomUUID();
        HeadToken tokens = new HeadToken(directory);
        String item = tokens.issue(victim, 2400);
        HeadToken.Voucher first = tokens.verify(item);
        HeadToken restarted = new HeadToken(directory);
        HeadToken.Voucher after = restarted.verify("Changed lore" + item);
        assertEquals(2400, after.credits);
        assertEquals(victim, after.victim);
        assertEquals(first.id, after.id);
        assertFalse(first.id.equals(tokens.verify(tokens.issue(victim, 2400)).id));
        assertNull(new HeadToken(temp.newFolder().toPath()).verify(item));
    }

    @Test public void rejectsBadHeads() throws Exception {
        HeadToken tokens = new HeadToken(temp.newFolder().toPath());
        String item = tokens.issue(UUID.randomUUID(), 100);
        assertNull(tokens.verify(null));
        assertNull(tokens.verify("Right-click for 9999 credits"));
        assertNull(tokens.verify(item.substring(0, item.length() - 1)));
        assertNull(tokens.verify(item + "x"));
        for (int i = 1; i < item.length(); i += 2) {
            char altered = item.charAt(i) == '1' ? '2' : '1';
            assertNull(tokens.verify(item.substring(0, i) + altered + item.substring(i + 1)));
        }
    }

    @Test(expected = IOException.class) public void preservesBrokenKey() throws Exception {
        Path folder = temp.newFolder().toPath();
        Files.write(folder.resolve("head.key"), new byte[5]);
        new HeadToken(folder);
    }
}
