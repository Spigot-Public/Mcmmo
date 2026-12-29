package com.gmail.nossr50.lifecycle;

import com.gmail.nossr50.util.scoreboards.LeaderboardPage;
import org.junit.Test;
import static org.junit.Assert.*;

public class PluginTasksTest {
    @Test public void saveScheduleDoesNotOverflowAtLargeIntervals() {
        assertEquals(12000L, PluginTasks.savePeriod(10));
        assertEquals(1200L * Integer.MAX_VALUE, PluginTasks.savePeriod(Integer.MAX_VALUE));
    }
    @Test public void topPositionsFollowTheDatabasePageSize() {
        assertEquals(1L, LeaderboardPage.first(1));
        assertEquals(11L, LeaderboardPage.first(2));
        assertEquals(20L, LeaderboardPage.first(2) + LeaderboardPage.SIZE - 1);
    }
}
