package com.gmail.nossr50.skills.archery;

import java.lang.ref.WeakReference;
import java.util.UUID;

import org.bukkit.entity.LivingEntity;
import org.bukkit.scheduler.BukkitRunnable;

public class TrackedEntity extends BukkitRunnable {
    private final WeakReference<LivingEntity> livingEntity;
    private final UUID id;
    private int arrowCount;

    protected TrackedEntity(LivingEntity livingEntity) {
        this.livingEntity = new WeakReference<>(livingEntity);
        this.id = livingEntity.getUniqueId();
    }

    @Override
    public void run() {
        if (expired()) Archery.removeFromTracker(this);
    }

    boolean expired() {
        LivingEntity target = livingEntity.get();
        return target == null || !target.isValid();
    }

    protected LivingEntity getLivingEntity() {
        return livingEntity.get();
    }

    protected UUID getID() {
        return id;
    }

    protected int getArrowCount() {
        return arrowCount;
    }

    protected void incrementArrowCount() {
        arrowCount++;
    }
}
