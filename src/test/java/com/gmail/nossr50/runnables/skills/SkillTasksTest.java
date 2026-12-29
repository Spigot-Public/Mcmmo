package com.gmail.nossr50.runnables.skills;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.junit.Test;

import static org.junit.Assert.*;

public class SkillTasksTest {
    private enum Ability { PICKAXE, SWORD }
    private enum Tool { PICKAXE }

    private static final class Scheduled implements BukkitTask {
        final Runnable action;
        final long ticks;
        boolean cancelled;

        Scheduled(Runnable action, long ticks) {
            this.action = action;
            this.ticks = ticks;
        }

        @Override public int getTaskId() { return 1; }
        @Override public Plugin getOwner() { return null; }
        @Override public boolean isSync() { return true; }
        @Override public void cancel() { cancelled = true; }
    }

    private final List<Scheduled> scheduled = new ArrayList<>();
    private final SkillTasks timers = new SkillTasks((action, delay) -> {
        Scheduled task = new Scheduled(action, delay);
        scheduled.add(task);
        return task;
    });
    private int callbacks;

    @Test public void aStaleCallbackCannotEndASecondActivation() {
        timers.schedule(Ability.PICKAXE, () -> fail("previous use"), 20);
        timers.schedule(Ability.PICKAXE, () -> callbacks++, 100);
        assertTrue(scheduled.get(0).cancelled);
        assertEquals(100, scheduled.get(1).ticks);
        scheduled.get(0).action.run();
        scheduled.get(1).action.run();
        scheduled.get(1).action.run();
        assertEquals(1, callbacks);
    }

    @Test public void callbackCanScheduleItsSuccessorWithoutCancellingAnUnrelatedTool() {
        timers.schedule(Tool.PICKAXE, () -> callbacks++, 80);
        timers.schedule(Ability.PICKAXE,
                () -> timers.schedule(Ability.PICKAXE, () -> callbacks += 10, 500), 40);
        scheduled.get(1).action.run();
        assertEquals(3, scheduled.size());
        assertFalse(scheduled.get(0).cancelled);
        scheduled.get(0).action.run();
        scheduled.get(2).action.run();
        assertEquals(11, callbacks);
    }

    @Test public void preparationResetAndLogoutCancelEveryPendingTimer() {
        timers.schedule(Tool.PICKAXE, () -> fail("old tool"), 80);
        timers.schedule(Ability.SWORD, () -> fail("old ability"), 600);
        timers.cancel(Tool.PICKAXE);
        assertTrue(scheduled.get(0).cancelled);
        assertFalse(scheduled.get(1).cancelled);
        timers.clear();
        timers.clear();
        for (Scheduled task : scheduled) {
            assertTrue(task.cancelled);
            task.action.run();
        }
    }
}
