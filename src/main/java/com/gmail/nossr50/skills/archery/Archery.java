package com.gmail.nossr50.skills.archery;

import org.bukkit.Material;
import org.bukkit.entity.LivingEntity;
import org.bukkit.inventory.ItemStack;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.AdvancedConfig;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.util.Misc;

public class Archery {
    private static final ArrowTracker ARROWS = new ArrowTracker(action ->
            MCMMO.p.getServer().getScheduler().runTaskLater(MCMMO.p, action, 12000L));

    public static int    skillShotIncreaseLevel      = AdvancedConfig.getInstance().getSkillShotIncreaseLevel();
    public static double skillShotIncreasePercentage = AdvancedConfig.getInstance().getSkillShotIncreasePercentage();
    public static double skillShotMaxBonusPercentage = AdvancedConfig.getInstance().getSkillShotBonusMax();
    public static double skillShotMaxBonusDamage     = AdvancedConfig.getInstance().getSkillShotDamageMax();

    public static double dazeBonusDamage = AdvancedConfig.getInstance().getDazeBonusDamage();

    public static final double DISTANCE_XP_MULTIPLIER = ExperienceConfig.getInstance().getArcheryDistanceMultiplier();

    protected static void incrementTrackerValue(LivingEntity livingEntity) {
        ARROWS.record(livingEntity);
    }

    protected static void addToTracker(LivingEntity livingEntity) {
        ARROWS.record(livingEntity);
    }

    protected static void removeFromTracker(TrackedEntity trackedEntity) {
        ARROWS.remove(trackedEntity);
    }

    public static void forget(LivingEntity entity) {
        ARROWS.take(entity.getUniqueId());
    }

    /** Consume the entry before spawning drops so nested events cannot retrieve it twice. */
    public static void arrowRetrievalCheck(LivingEntity livingEntity) {
        int arrows = ARROWS.take(livingEntity.getUniqueId());
        if (arrows > 0) {
            Misc.dropItems(livingEntity.getLocation(), new ItemStack(Material.ARROW), arrows);
        }
    }
}
