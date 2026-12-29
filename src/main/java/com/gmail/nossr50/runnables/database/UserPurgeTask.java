package com.gmail.nossr50.runnables.database;

import java.util.concurrent.atomic.AtomicBoolean;
import org.bukkit.scheduler.BukkitRunnable;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.Config;

/** Never queue a second purge behind an unfinished pass, or leave a lock held after a failed write. */
public class UserPurgeTask extends BukkitRunnable {
    private final AtomicBoolean running = new AtomicBoolean();

    @Override public void run() {
        if (DatabaseConversionTask.inProgress() || !running.compareAndSet(false, true)) return;
        try {
            MCMMO.getDatabaseManager().purgePowerlessUsers();
            if (Config.getInstance().getOldUsersCutoff() != -1) MCMMO.getDatabaseManager().purgeOldUsers();
        } finally {
            running.set(false);
        }
    }
}
