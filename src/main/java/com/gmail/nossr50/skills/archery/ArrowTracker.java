package com.gmail.nossr50.skills.archery;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import org.bukkit.entity.LivingEntity;

/** Main-thread arrow counts. A single lazy sweep replaces one repeating task per target. */
final class ArrowTracker {
    private final Map<UUID, TrackedEntity> targets = new HashMap<>();
    private final Consumer<Runnable> scheduleSweep;
    private boolean scheduled;

    ArrowTracker(Consumer<Runnable> scheduleSweep) {
        this.scheduleSweep = scheduleSweep;
    }

    void record(LivingEntity target) {
        UUID id = target.getUniqueId();
        TrackedEntity entry = targets.get(id);
        if (entry == null || entry.getLivingEntity() == null) {
            entry = new TrackedEntity(target);
            targets.put(id, entry);
        }
        entry.incrementArrowCount();

        if (!scheduled) {
            scheduleSweep.accept(this::sweep);
            scheduled = true;
        }
    }

    private void sweep() {
        targets.values().removeIf(TrackedEntity::expired);
        scheduled = !targets.isEmpty();
        if (scheduled) scheduleSweep.accept(this::sweep);
    }

    int take(UUID id) {
        TrackedEntity entry = targets.remove(id);
        return entry == null ? 0 : entry.getArrowCount();
    }

    void remove(TrackedEntity entry) {
        targets.remove(entry.getID(), entry);
    }
}
