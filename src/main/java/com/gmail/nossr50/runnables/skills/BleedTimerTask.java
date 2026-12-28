package com.gmail.nossr50.runnables.skills;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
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
    private static Map<LivingEntity, Integer> bleedList = new HashMap<LivingEntity, Integer>();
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
        for (Iterator<Entry<LivingEntity, Integer>> bleedIterator = bleedList.entrySet().iterator(); bleedIterator.hasNext(); ) {
            Entry<LivingEntity, Integer> entry = bleedIterator.next();
            LivingEntity entity = entry.getKey();

            if (entry.getValue() <= 0 || !entity.isValid() || !goreAllowed(entity)) {
                bleedIterator.remove();
                goreOwners.remove(entity.getUniqueId());
                continue;
            }

            double damage;

            if (entity instanceof Player) {
                damage = AdvancedConfig.getInstance().getBleedDamagePlayer();
                Player player = (Player) entity;

                if (!player.isOnline()) {
                    continue;
                }

                // Never kill with Bleeding
                if (player.getHealth() - damage > 0) {
                    CombatUtils.dealDamage(player, damage);
                    ParticleEffectUtils.playBleedEffect(entity);
                }

                entry.setValue(entry.getValue() - 1);

                if (entry.getValue() <= 0) {
                    goreOwners.remove(entity.getUniqueId());
                    player.sendMessage(LocaleLoader.getString("Swords.Combat.Bleeding.Stopped"));
                }
            }
            else {
                damage = AdvancedConfig.getInstance().getBleedDamageMobs();

                // Anticipate the entity's death to prevent CME because of our EntityDeathEvent listener
                if (entity.getHealth() - damage > 0) {
                    entry.setValue(entry.getValue() - 1);
                }
                else {
                    bleedIterator.remove();
                }

                CombatUtils.dealDamage(entity, damage);
                ParticleEffectUtils.playBleedEffect(entity);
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
        int newTicks = ticks;

        if (bleedList.containsKey(entity)) {
            newTicks += bleedList.get(entity);
            bleedList.put(entity, Math.min(newTicks, MAX_BLEED_TICKS));
        }
        else {
            bleedList.put(entity, Math.min(newTicks, MAX_BLEED_TICKS));
        }
    }

    public static boolean isBleeding(LivingEntity entity) {
        return bleedList.containsKey(entity);
    }
}
