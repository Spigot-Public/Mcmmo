package com.gmail.nossr50.runnables.database;

import java.util.concurrent.atomic.AtomicReference;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.database.DatabaseManager;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.runnables.player.PlayerProfileLoadingTask;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.upgrade.ConversionBackup;

/** Only one import may own the destination. The command saves loaded profiles
 * and makes a recovery backup before handing the temporary source to this job. */
public class DatabaseConversionTask extends BukkitRunnable {
    private static final AtomicReference<DatabaseConversionTask> active = new AtomicReference<>();

    private final DatabaseManager sourceDatabase;
    private final CommandSender sender;
    private final String message;
    private boolean closed;

    public DatabaseConversionTask(DatabaseManager sourceDatabase, CommandSender sender, String oldType, String newType) {
        this.sourceDatabase = sourceDatabase;
        this.sender = sender;
        message = LocaleLoader.getString("Commands.mcconvert.Database.Finish", oldType, newType);
    }

    public static boolean inProgress() {
        return active.get() != null;
    }

    public void start() {
        if (!active.compareAndSet(null, this)) {
            closeSource(null);
            sender.sendMessage(LocaleLoader.getString("Commands.Database.Processing"));
            return;
        }
        try {
            UserManager.clearAll();
            runTaskAsynchronously(MCMMO.p);
        } catch (RuntimeException e) {
            finish(closeSource(e));
        }
    }

    @Override
    public void run() {
        RuntimeException failure;
        synchronized (this) {
            if (closed) return;
            failure = importAndClose(MCMMO.getDatabaseManager());
        }
        if (MCMMO.p.isEnabled()) {
            MCMMO.p.getServer().getScheduler().runTask(MCMMO.p, () -> finish(failure));
        }
    }

    synchronized RuntimeException importAndClose(DatabaseManager destination) {
        if (closed) return new IllegalStateException("Database conversion is already closed");
        RuntimeException failure = null;
        try {
            sourceDatabase.convertUsers(destination);
        } catch (RuntimeException e) {
            failure = e;
        } finally {
            failure = closeSource(failure);
        }
        return failure;
    }

    private synchronized RuntimeException closeSource(RuntimeException failure) {
        if (closed) return failure;
        closed = true;
        try {
            sourceDatabase.onDisable();
        } catch (RuntimeException e) {
            if (failure == null) return e;
            if (e != failure) failure.addSuppressed(e);
        }
        return failure;
    }

    private void finish(RuntimeException failure) {
        // A failed import must still restore online profiles from the active store.
        if (active.compareAndSet(this, null)) {
            for (Player player : MCMMO.p.getServer().getOnlinePlayers()) {
                new PlayerProfileLoadingTask(player).runTaskLaterAsynchronously(MCMMO.p, 1);
            }
        }
        if (failure == null) sender.sendMessage(message);
        else ConversionBackup.failed(sender, failure);
    }

    /** Wait for a running import to leave the destination or close a queued one before dispatch. */
    public static void finishBeforeShutdown() {
        DatabaseConversionTask job = active.get();
        if (job == null) return;
        RuntimeException failure = job.closeSource(null);
        active.compareAndSet(job, null);
        if (failure != null) ConversionBackup.failed(job.sender, failure);
    }
}
