package com.gmail.nossr50.runnables.skills;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

import org.bukkit.scheduler.BukkitTask;

import com.gmail.nossr50.plugin.MCMMO;

/**
 * One synchronous timer per tool or ability in a player session. An ability's
 * expiry hands its slot over to its cooldown reminder. Re-arming a tool or
 * refreshing an ability invalidates older callbacks, even on the same tick.
 */
public final class SkillTasks {
    private final Map<Enum<?>, Pending> pending = new HashMap<>();
    private final BiFunction<Runnable, Long, BukkitTask> scheduler;

    public SkillTasks() {
        this((task, ticks) -> MCMMO.p.getServer().getScheduler().runTaskLater(MCMMO.p, task, ticks));
    }

    SkillTasks(BiFunction<Runnable, Long, BukkitTask> scheduler) {
        this.scheduler = scheduler;
    }

    public void schedule(Enum<?> key, Runnable action, long ticks) {
        Pending next = new Pending(key, action);
        next.handle = scheduler.apply(next, ticks);
        Pending old = pending.put(key, next);
        if (old != null) old.handle.cancel();
    }

    public void cancel(Enum<?> key) {
        Pending old = pending.remove(key);
        if (old != null) old.handle.cancel();
    }

    public void clear() {
        for (Pending task : pending.values()) task.handle.cancel();
        pending.clear();
    }

    private final class Pending implements Runnable {
        private final Enum<?> key;
        private final Runnable action;
        private BukkitTask handle;

        Pending(Enum<?> key, Runnable action) {
            this.key = key;
            this.action = action;
        }

        @Override public void run() {
            if (pending.remove(key, this)) action.run();
        }
    }
}
