package com.gmail.nossr50.runnables.skills;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.skills.taming.WolfProtection;
import com.gmail.nossr50.util.skills.CombatUtils;
import com.gmail.nossr50.util.skills.ParticleEffectUtils;

public class BleedTimerTask extends BukkitRunnable {
    private final static int MAX_BLEED_TICKS = 10;
    private static final Map<LivingEntity, Integer> bleedList = new HashMap<>();
    private static final Map<UUID, UUID> goreOwners = new HashMap<UUID, UUID>();

    private static boolean goreAllowed(LivingEntity entity) {
        if (!(entity instanceof Player)) {
            return true;
        }
        UUID owner = goreOwners.get(entity.getUniqueId());
        return owner == null || WolfProtection.allows(Bukkit.getPlayer(owner), (Player) entity, null);
    }

    @Override
    public void run() {
        if (bleedList.isEmpty()) return;
        // Damage can synchronously trigger death, logout or another plugin's
        // bleed changes. Never hold a live map iterator across these callbacks.
        for (LivingEntity entity : new ArrayList<>(bleedList.keySet())) {
            if (!entity.isValid() || (entity instanceof Player && !((Player) entity).isOnline()) || !goreAllowed(entity)) {
                remove(entity);
                continue;
            }
            Integer ticks = bleedList.get(entity);
            if (ticks == null) continue;

            boolean player = entity instanceof Player;
            double damage = player ? AdvancedConfig.getInstance().getBleedDamagePlayer()
                    : AdvancedConfig.getInstance().getBleedDamageMobs();
            boolean lethal = entity.getHealth() - damage <= 0;

            if (ticks <= 1 || (!player && lethal)) remove(entity);
            else bleedList.put(entity, ticks - 1);

            // Never kill a player with bleeding.
            if (!player || !lethal) {
                CombatUtils.dealDamage(entity, damage);
                ParticleEffectUtils.playBleedEffect(entity);
            }
            if (player && ticks <= 1 && !isBleeding(entity)) {
                ((Player) entity).sendMessage(LocaleLoader.getString("Taming.Combat.Bleeding.Stopped"));
            }
        }
    }

    /**
     * Instantly Bleed out a LivingEntity
     *
     * @param entity LivingEntity to bleed out
     */
    public static void bleedOut(LivingEntity entity) {
        Integer ticks = bleedList.remove(entity);
        if (ticks != null) {
            boolean allowed = goreAllowed(entity);
            goreOwners.remove(entity.getUniqueId());
            if (allowed && ticks > 0) {
                CombatUtils.dealDamage(entity, ticks * 2);
            }
        }
    }

    /**
     * Remove a LivingEntity from the bleedList if it is in it
     *
     * @param entity LivingEntity to remove
     */
    public static void remove(LivingEntity entity) {
        bleedList.remove(entity);
        goreOwners.remove(entity.getUniqueId());
    }

    public static void addGore(LivingEntity target, int ticks, Player owner) {
        if (ticks <= 0) return;
        if (target instanceof Player) {
            goreOwners.put(target.getUniqueId(), owner.getUniqueId());
        }
        add(target, ticks);
    }

    /**
     * Add a LivingEntity to the bleedList if it is not in it.
     *
     * @param entity LivingEntity to add
     * @param ticks Number of bleeding ticks
     */
    public static void add(LivingEntity entity, int ticks) {
        if (ticks <= 0) return;
        int current = bleedList.getOrDefault(entity, 0);
        bleedList.put(entity, current + Math.min(ticks, MAX_BLEED_TICKS - current));
    }

    public static boolean isBleeding(LivingEntity entity) {
        return bleedList.containsKey(entity);
    }
}
