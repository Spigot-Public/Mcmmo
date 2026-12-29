package com.gmail.nossr50.runnables;

import org.bukkit.scheduler.BukkitRunnable;
import com.gmail.nossr50.runnables.database.DatabaseConversionTask;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PendingProfileSaves;
import com.gmail.nossr50.runnables.player.PlayerProfileSaveTask;
import com.gmail.nossr50.util.player.UserManager;

public class SaveTimerTask extends BukkitRunnable {
    @Override
    public void run() {
        if (DatabaseConversionTask.inProgress()) return;
        // All player data will be saved periodically through this
        int count = 1;

        for (McMMOPlayer skillPlayer : UserManager.getPlayers()) {
            // A removal or conversion must drain even delayed timer writes before changing the record.
            PendingProfileSaves.queue(skillPlayer.getProfile());
            new PlayerProfileSaveTask(skillPlayer.getProfile()).runTaskLaterAsynchronously(MCMMO.p, count);
            count++;
        }
    }
}
