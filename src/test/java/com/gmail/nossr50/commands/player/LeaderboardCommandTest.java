package com.gmail.nossr50.commands.player;

import com.gmail.nossr50.util.scoreboards.LeaderboardPage;
import org.junit.Test;
import static org.junit.Assert.*;

public class LeaderboardCommandTest {
    @Test public void invalidPagesCannotWrapTheLastRankOrTheSqlOffset() {
        int lastPage = Integer.MAX_VALUE / LeaderboardPage.SIZE;
        assertTrue(MctopCommand.validPage(1));
        assertTrue(MctopCommand.validPage(lastPage));
        assertFalse(MctopCommand.validPage(0));
        assertFalse(MctopCommand.validPage(-1));
        assertFalse(MctopCommand.validPage(Integer.MIN_VALUE));
        assertFalse(MctopCommand.validPage(lastPage + 1));
        assertFalse(MctopCommand.validPage(Integer.MAX_VALUE));
    }
}
