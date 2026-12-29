package com.gmail.nossr50.lifecycle;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.database.DatabaseManager;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.runnables.database.DatabaseConversionTask;
import com.gmail.nossr50.skills.alchemy.Alchemy;
import com.gmail.nossr50.skills.heads.HeadRewards;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.scoreboards.ScoreboardManager;
import java.io.IOException;
import net.shatteredlands.shatt.backup.ZipLibrary;
import org.bukkit.event.HandlerList;

/** Stop producers before flushing users. Never write empty stores after a partial startup. */
public final class Shutdown {
    private final mcMMO plugin;

    public Shutdown(mcMMO plugin) {
        this.plugin = plugin;
    }

    public void stop(HeadRewards rewards) {
        DatabaseManager database = MCMMO.getDatabaseManager();
        try {
            finish("Profiles", DatabaseConversionTask::finishBeforeShutdown);
            if (rewards != null) finish("Players", rewards::close);
            plugin.getServer().getScheduler().cancelTasks(plugin);
            HandlerList.unregisterAll(plugin);
            if (database != null && MCMMO.getFormulaManager() != null && MCMMO.getPlaceStore() != null) {
                flush();
            }
        } finally {
            if (database != null) database.onDisable();
        }
    }

    private void flush() {
        // A failure in one subsystem must not skip the remaining saves.
        finish("Brewing", Alchemy::finishAllBrews);
        finish("Profiles", UserManager::saveAll);
        finish("Players", UserManager::clearAll);
        finish("Scoreboards", ScoreboardManager::teardownAll);
        finish("Formula", MCMMO.getFormulaManager()::saveFormula);
        finish("Blocks", MCMMO.getPlaceStore()::saveAll);
        finish("Cleanup", MCMMO.getPlaceStore()::cleanUp);

        if (Config.getInstance().getBackupsEnabled()) {
            try {
                ZipLibrary.mcMMOBackup();
            }
            catch (IOException | RuntimeException | LinkageError e) {
                plugin.getLogger().log(java.util.logging.Level.SEVERE, LocaleLoader.getString("Console.Plugin.BackupMissing"), e);
                if (e instanceof NoClassDefFoundError) plugin.getLogger().info(LocaleLoader.getString("Console.Plugin.JarWarning"));
            }
        }
    }

    private void finish(String action, Runnable task) {
        try {
            task.run();
        } catch (RuntimeException e) {
            plugin.getLogger().log(java.util.logging.Level.SEVERE, LocaleLoader.getString("Console.Plugin.ShutdownFailed", LocaleLoader.getString("Console.Shutdown." + action)), e);
        }
    }

}
