package com.gmail.nossr50.credits;

import com.gmail.nossr50.datatypes.skills.SkillType;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.IllegalPluginAccessException;
import org.bukkit.plugin.java.JavaPlugin;

/** Serialize account operations. Only completion handlers interact with Bukkit players. */
final class CreditTasks implements AutoCloseable {
    interface Work {
        Runnable execute(CreditStore store) throws SQLException, CreditStore.Rejected;
    }

    // Bukkit 1.8.8 does not order callbacks scheduled for the same tick. Deliver
    // replies in commit order and send the last saved balance for each viewer once.
    static final class Batch {
        final List<Runnable> replies = new ArrayList<>();
        final Map<UUID, Long> balances = new HashMap<>();

        void add(Map<UUID, Long> changes, Runnable reply) {
            if (reply != null) replies.add(reply);
            balances.putAll(changes);
        }
    }

    private Batch pending;
    private final JavaPlugin plugin;
    private final CreditSettings settings;
    private final CreditStore store;
    private final BiConsumer<UUID, Long> onBalance;
    private final ThreadPoolExecutor writer = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS,
            new LinkedBlockingQueue<>(), task -> {
                Thread thread = new Thread(task, "MCMMO credits");
                thread.setDaemon(true);
                return thread;
            });
    // Reservations in this set have not reached the main thread and cannot have changed a level.
    private final Set<UUID> undelivered = ConcurrentHashMap.newKeySet();
    private final Map<UUID, String> uncharged = new ConcurrentHashMap<>();
    private volatile boolean closing;
    private boolean draining;

    CreditTasks(JavaPlugin plugin, CreditSettings settings, CreditStore store, BiConsumer<UUID, Long> onBalance) {
        this.plugin = plugin;
        this.settings = settings;
        this.store = store;
        this.onBalance = onBalance;
    }

    void submit(CommandSender sender, Work work) {
        submit(sender, work, () -> {});
    }

    void submit(CommandSender sender, Work work, Runnable failed) {
        // All submissions are on the server thread. Throttle new requests but always
        // leave room to finish an existing reservation, even during a command flood.
        if (closing || writer.getQueue().size() >= 256) {
            reject(sender, "Unavailable", failed);
            return;
        }
        enqueue(sender, work, failed);
    }

    // One lookup per join must survive the command queue limit. Never do I/O on the game thread.
    void loadOwnership(Work work) {
        if (!closing) enqueue(null, work, () -> {});
    }

    void settle(Player player, Work work, Runnable failed) {
        enqueue(player, work, failed);
    }

    private void enqueue(CommandSender sender, Work work, Runnable failed) {
        try {
            writer.execute(() -> {
                Runnable reply;
                try {
                    if (closing) startDrain();
                    reply = work.execute(store);
                } catch (CreditStore.Rejected e) {
                    reply = () -> reject(sender, message(e.reason()), failed);
                } catch (SQLException | RuntimeException | LinkageError e) {
                    plugin.getLogger().log(Level.SEVERE, "MCMMO credit operation failed", e);
                    reply = () -> reject(sender, "Unavailable", failed);
                }
                Map<UUID, Long> changes = store.drainBalances();
                if (closing || (reply == null && changes.isEmpty())) return;
                schedule(changes, reply);
            });
        } catch (RejectedExecutionException busy) {
            reject(sender, "Unavailable", failed);
        }
    }

    private synchronized void schedule(Map<UUID, Long> changes, Runnable reply) {
        if (closing) return;
        if (pending != null) {
            pending.add(changes, reply);
            return;
        }
        pending = new Batch();
        pending.add(changes, reply);
        try {
            plugin.getServer().getScheduler().runTask(plugin, this::deliver);
        } catch (IllegalPluginAccessException stopped) {
            pending = null;
            if (plugin.isEnabled()) throw stopped;
        }
    }

    private void deliver() {
        Batch batch;
        synchronized (this) {
            batch = pending;
            pending = null;
        }
        // Never hold the worker lock while invoking Bukkit or a third-party plugin.
        for (Runnable reply : batch.replies) {
            if (closing) return;
            try {
                reply.run();
            } catch (RuntimeException | LinkageError failure) {
                plugin.getLogger().log(Level.SEVERE, "MCMMO credit callback failed", failure);
            }
        }
        // A reply may have opened a menu with an earlier snapshot from this batch.
        for (Map.Entry<UUID, Long> entry : batch.balances.entrySet()) {
            if (closing) return;
            try {
                onBalance.accept(entry.getKey(), entry.getValue());
            } catch (RuntimeException | LinkageError failure) {
                plugin.getLogger().log(Level.WARNING, "Could not refresh credits for " + entry.getKey(), failure);
            }
        }
    }

    private void reject(CommandSender sender, String key, Runnable failed) {
        failed.run();
        if (sender != null && (!(sender instanceof Player) || ((Player) sender).isOnline())) {
            settings.send(sender, key, "", 0);
        }
    }

    private static String message(CreditStore.Reason reason) {
        switch (reason) {
            case SELF: return "CreditSelf";
            case INVALID_AMOUNT: return "NumberInteger";
            case INSUFFICIENT: return "InsufficientFunds";
            case OVERFLOW: return "Unavailable";
            case PENDING: return "Pending";
            case ALREADY_UNLOCKED: return "Cancelled";
            default: return "Unavailable";
        }
    }

    void reserve(Player player, String skill, int before, int amount, Runnable next, Runnable failed) {
        UUID id = player.getUniqueId();
        submit(player, db -> {
            try {
                db.reserve(id, skill, before, amount);
            } catch (CreditStore.Rejected rejection) {
                return () -> {
                    failed.run();
                    if (player.isOnline()) settings.skillMessage(player, message(rejection.reason()),
                            SkillType.valueOf(skill), amount, 0);
                };
            }
            undelivered.add(id);
            return () -> {
                undelivered.remove(id);
                next.run();
            };
        }, failed);
    }

    void reserveUnlock(Player player, String skill, long price, Runnable charge, Runnable failed) {
        UUID id = player.getUniqueId();
        submit(player, db -> {
            db.reserveUnlock(id, skill, price);
            uncharged.put(id, skill);
            return () -> {
                uncharged.remove(id, skill);
                charge.run();
            };
        }, failed);
    }

    // The last queued task owns cleanup. Do not repeatedly wait for a locked database on shutdown.
    private void startDrain() throws SQLException {
        if (!draining) {
            store.stopWaitingForLocks();
            draining = true;
        }
    }

    @Override public void close() {
        closing = true;
        writer.execute(this::finishClosing);
        writer.shutdown();
        try {
            if (!writer.awaitTermination(8, TimeUnit.SECONDS)) {
                plugin.getLogger().severe("MCMMO credit storage is still draining. Check pending transactions before retrying.");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    private void finishClosing() {
        try (CreditStore db = store) {
            startDrain();
            for (Map.Entry<UUID, String> entry : uncharged.entrySet()) {
                try {
                    db.finishUnlock(entry.getKey(), entry.getValue(), false);
                } catch (SQLException e) {
                    plugin.getLogger().log(Level.SEVERE, "Could not clear unpaid skill reservation " + entry, e);
                }
            }
            for (UUID id : undelivered) {
                try {
                    db.finish(id, false);
                } catch (SQLException e) {
                    plugin.getLogger().log(Level.SEVERE, "Could not return reserved credits for " + id, e);
                }
            }
        } catch (SQLException e) {
            plugin.getLogger().log(Level.SEVERE, "Could not close the MCMMO credit store cleanly", e);
        }
    }
}
