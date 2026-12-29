package com.gmail.nossr50.runnables.player;

import org.bukkit.scheduler.BukkitRunnable;
import com.gmail.nossr50.runnables.database.DatabaseConversionTask;

import com.gmail.nossr50.datatypes.player.PlayerProfile;

public class PlayerProfileSaveTask extends BukkitRunnable {
    private final PlayerProfile playerProfile;

    public PlayerProfileSaveTask(PlayerProfile playerProfile) {
        this.playerProfile = playerProfile;
    }

    @Override
    public void run() {
        if (DatabaseConversionTask.inProgress()) return;
        playerProfile.save();
    }
}
