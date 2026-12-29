package com.gmail.nossr50.lifecycle;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.runnables.SaveTimerTask;
import com.gmail.nossr50.runnables.UpdaterResultAsyncTask;
import com.gmail.nossr50.runnables.backups.CleanBackupsTask;
import com.gmail.nossr50.runnables.database.UserPurgeTask;
import com.gmail.nossr50.runnables.player.ClearRegisteredXPGainTask;
import com.gmail.nossr50.runnables.player.PlayerProfileLoadingTask;
import com.gmail.nossr50.runnables.player.PowerLevelUpdatingTask;
import com.gmail.nossr50.runnables.skills.BleedTimerTask;
import com.gmail.nossr50.util.Misc;
import org.bukkit.entity.Player;

/** All recurring jobs are owned by this plugin and cancelled together on shutdown. */
public final class PluginTasks {
    private static final long SECOND = Misc.TICK_CONVERSION_FACTOR;
    private PluginTasks() {}

    static long savePeriod(int minutes) {
        if (minutes <= 0) throw new IllegalArgumentException("General.Save_Interval");
        return minutes * 60L * SECOND;
    }

    public static void start(mcMMO plugin) {
        Config config = Config.getInstance();
        long period = savePeriod(config.getSaveInterval());
        new SaveTimerTask().runTaskTimer(plugin, period, period);
        new CleanBackupsTask().runTaskAsynchronously(plugin);
        new BleedTimerTask().runTaskTimer(plugin, 2 * SECOND, 2 * SECOND);
        long purge = config.getPurgeInterval() * 3600L * SECOND;
        if (purge == 0) new UserPurgeTask().runTaskLaterAsynchronously(plugin, 2 * SECOND);
        else if (purge > 0) new UserPurgeTask().runTaskTimerAsynchronously(plugin, purge, purge);

        // The first run also removes a leftover objective if tags have been disabled.
        new PowerLevelUpdatingTask().runTaskTimer(plugin, 2 * SECOND, 2 * SECOND);
        if (ExperienceConfig.getInstance().getDiminishedReturnsEnabled()) {
            new ClearRegisteredXPGainTask().runTaskTimer(plugin, 3 * SECOND, 3 * SECOND);
        }
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            new PlayerProfileLoadingTask(player).runTaskLaterAsynchronously(plugin, 1);
        }
        if (plugin.getServer().getPluginManager().getPlugin("Vault") != null) {
            plugin.getServer().getScheduler().runTask(plugin, plugin.getEconomy()::logConnection);
        }
        if (config.getUpdateCheckEnabled()) new UpdaterResultAsyncTask(plugin).runTaskAsynchronously(plugin);
    }
}
