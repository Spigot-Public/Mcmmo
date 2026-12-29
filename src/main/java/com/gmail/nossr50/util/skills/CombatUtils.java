package com.gmail.nossr50.util.skills;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

import org.bukkit.Material;
import org.bukkit.entity.AnimalTamer;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Guardian;
import org.bukkit.entity.IronGolem;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Skeleton;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.Wolf;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.EntityDamageEvent.DamageModifier;
import org.bukkit.inventory.ItemStack;
import org.bukkit.projectiles.ProjectileSource;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.datatypes.skills.XPGainReason;
import com.gmail.nossr50.events.fake.FakeEntityDamageByEntityEvent;
import com.gmail.nossr50.events.fake.FakeEntityDamageEvent;
import com.gmail.nossr50.runnables.skills.AwardCombatXpTask;
import com.gmail.nossr50.skills.acrobatics.AcrobaticsManager;
import com.gmail.nossr50.skills.taming.TamingManager;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.MobHealthbarUtils;
import com.gmail.nossr50.util.player.UserManager;
import com.google.common.collect.ImmutableMap;

public final class CombatUtils {
    private CombatUtils() {}

    private static void processTamingCombat(LivingEntity target, McMMOPlayer skillPlayer, Wolf wolf, EntityDamageByEntityEvent event) {
        double initialDamage = event.getDamage();
        double finalDamage = initialDamage;

        TamingManager tamingManager = skillPlayer.getTamingManager();

        if (tamingManager.canUseFastFoodService()) {
            tamingManager.fastFoodService(wolf, event.getDamage());
        }

        tamingManager.pummel(target, wolf);

        if (tamingManager.canUseSharpenedClaws()) {
            finalDamage += tamingManager.sharpenedClaws();
        }

        if (tamingManager.canUseGore()) {
            finalDamage += tamingManager.gore(target, initialDamage);
        }

        applyScaledModifiers(initialDamage, finalDamage, event);
        startGainXp(skillPlayer, target, SkillType.TAMING, event);
    }

    /**
     * Apply Taming effects and the defending player's Acrobatics dodge.
     *
     * @param event The event to run the combat checks on.
     */
    public static void processCombatAttack(EntityDamageByEntityEvent event, Entity attacker, LivingEntity target) {
        if (event.isCancelled()) {
            return;
        }
        Entity damager = event.getDamager();
        EntityType entityType = damager.getType();

        if (damager instanceof Player && target instanceof Tameable) {
            Player player = (Player) damager;
            ItemStack heldItem = player.getItemInHand();
            if (heldItem != null && heldItem.getType() == Material.BONE) {
                McMMOPlayer profile = UserManager.getPlayerIfLoaded(player);
                if (profile != null && SkillType.TAMING.getPermissions(player) && profile.getTamingManager().canUseBeastLore()) {
                    profile.getTamingManager().beastLore(target);
                    event.setCancelled(true);
                    return;
                }
            }
        }
        else if (entityType == EntityType.WOLF) {
            Wolf wolf = (Wolf) damager;
            AnimalTamer tamer = wolf.getOwner();
            if (tamer instanceof Player && SkillType.TAMING.shouldProcess(target)) {
                Player master = (Player) tamer;
                McMMOPlayer profile = UserManager.getPlayerIfLoaded(master);
                if (profile != null && !Misc.isNPCEntity(master) && SkillType.TAMING.getPermissions(master)) {
                    processTamingCombat(target, profile, wolf, event);
                }
            }
        }
        else if (entityType == EntityType.ARROW && target.getType() != EntityType.CREEPER) {
            ProjectileSource shooter = ((Arrow) damager).getShooter();
            if (shooter instanceof Player) {
                Player player = (Player) shooter;
                McMMOPlayer profile = UserManager.getPlayerIfLoaded(player);
                if (profile != null && !Misc.isNPCEntity(player)
                        && SkillType.TAMING.shouldProcess(target) && SkillType.TAMING.getPermissions(player)) {
                    profile.getTamingManager().attackTarget(target);
                }
            }
        }

        if (target instanceof Player) {
            if (Misc.isNPCEntity(target)) {
                return;
            }

            Player player = (Player) target;
            McMMOPlayer skillPlayer = UserManager.getPlayerIfLoaded(player);
            if (skillPlayer == null) {
                return;
            }
            AcrobaticsManager acrobaticsManager = skillPlayer.getAcrobaticsManager();

            if (SkillType.ACROBATICS.getPermissions(player) && acrobaticsManager.canDodge(attacker)) {
                event.setDamage(acrobaticsManager.dodgeCheck(event.getDamage()));
            }
        }
    }

    /**
     * Attempt to damage target for value dmg with reason CUSTOM
     *
     * @param target LivingEntity which to attempt to damage
     * @param damage Amount of damage to attempt to do
     */
    @Deprecated
    public static void dealDamage(LivingEntity target, double damage) {
        dealDamage(target, damage, DamageCause.CUSTOM, null);
    }

    /**
     * Attempt to damage target for value dmg with reason ENTITY_ATTACK with damager attacker
     *
     * @param target LivingEntity which to attempt to damage
     * @param damage Amount of damage to attempt to do
     * @param attacker Player to pass to event as damager
     */
    @Deprecated
    public static void dealDamage(LivingEntity target, double damage, LivingEntity attacker) {
        dealDamage(target, damage, DamageCause.ENTITY_ATTACK, attacker);
    }

    /**
     * Attempt to damage target for value dmg with reason ENTITY_ATTACK with damager attacker
     *
     * @param target LivingEntity which to attempt to damage
     * @param damage Amount of damage to attempt to do
     * @param attacker Player to pass to event as damager
     */
    public static void dealDamage(LivingEntity target, double damage, Map<DamageModifier, Double> modifiers, LivingEntity attacker) {
        if (target.isDead()) {
            return;
        }

        double allowed = callFakeDamageEvent(attacker, target, damage, modifiers);
        if (allowed > 0) {
            target.damage(allowed);
        }
    }

    /**
     * Attempt to damage target for value dmg with reason ENTITY_ATTACK with damager attacker
     *
     * @param target LivingEntity which to attempt to damage
     * @param damage Amount of damage to attempt to do
     * @param attacker Player to pass to event as damager
     */
    @Deprecated
    public static void dealDamage(LivingEntity target, double damage, DamageCause cause, Entity attacker) {
        if (target.isDead()) {
            return;
        }

        double allowed = callFakeDamageEvent(attacker, target, cause, damage);
        if (allowed > 0) {
            target.damage(allowed);
        }
    }

    public static void startGainXp(McMMOPlayer skillPlayer, LivingEntity target, SkillType skillType) {
        startGainXp(skillPlayer, target, skillType, null);
    }

    /**
     * Start the task that gives combat XP.
     *
     * @param skillPlayer The attacking player
     * @param target The defending entity
     * @param skillType The skill being used
     */
    private static void startGainXp(McMMOPlayer skillPlayer, LivingEntity target, SkillType skillType, EntityDamageEvent hit) {
        if (!skillType.shouldProcess(target)) {
            return;
        }
        double baseXP = 0;
        // Wolf attacks earn PvP XP only for hits on players.
        boolean pvp = skillType == SkillType.TAMING ? target instanceof Player : SkillType.isPvpTarget(target);
        XPGainReason xpGainReason = pvp ? XPGainReason.PVP : XPGainReason.PVE;

        if (xpGainReason == XPGainReason.PVP && !ExperienceConfig.getInstance().getExperienceGainsPlayerVersusPlayerEnabled()) {
            return;
        }

        if (target instanceof Player) {
            Player defender = (Player) target;

            if (defender.isOnline() && SkillUtils.cooldownExpired(skillPlayer.getRespawnATS(), Misc.PLAYER_RESPAWN_COOLDOWN_SECONDS)) {
                baseXP = 20 * ExperienceConfig.getInstance().getPlayerVersusPlayerXP();
            }
        }
        else {
            if (MCMMO.getModManager().isCustomEntity(target)) {
                baseXP = MCMMO.getModManager().getEntity(target).getXpMultiplier();
            }
            else if (target instanceof Animals) {
                baseXP = ExperienceConfig.getInstance().getAnimalsXP();
            }
            else {
                EntityType type = target.getType();

                switch (type) {
                    case BAT:
                    case SQUID:
                    case RABBIT:
                        baseXP = ExperienceConfig.getInstance().getAnimalsXP();
                        break;

                    case BLAZE:
                    case CAVE_SPIDER:
                    case CREEPER:
                    case ENDER_DRAGON:
                    case ENDERMAN:
                    case GHAST:
                    case GIANT:
                    case MAGMA_CUBE:
                    case PIG_ZOMBIE:
                    case SILVERFISH:
                    case SLIME:
                    case SPIDER:
                    case WITCH:
                    case WITHER:
                    case ZOMBIE:
                    case ENDERMITE:
                        baseXP = ExperienceConfig.getInstance().getCombatXP(type);
                        break;

                    case SKELETON:
                        switch (((Skeleton) target).getSkeletonType()) {
                            case WITHER:
                                baseXP = ExperienceConfig.getInstance().getWitherSkeletonXP();
                                break;
                            default:
                                baseXP = ExperienceConfig.getInstance().getCombatXP(type);
                                break;
                        }
                        break;

                    case IRON_GOLEM:
                        if (!((IronGolem) target).isPlayerCreated()) {
                            baseXP = ExperienceConfig.getInstance().getCombatXP(type);
                        }
                        break;

                    case GUARDIAN:
                        if (((Guardian) target).isElder()) {
                            baseXP = ExperienceConfig.getInstance().getElderGuardianXP();
                        } else {
                            baseXP = ExperienceConfig.getInstance().getCombatXP(type);
                        }
                        break;

                    default:
                        baseXP = 1.0;
                        MCMMO.getModManager().addCustomEntity(target);
                        break;
                }
            }

            if (target.hasMetadata(MCMMO.entityMetadataKey)) {
                baseXP *= ExperienceConfig.getInstance().getSpawnedMobXpMultiplier();
            }

            if (target.hasMetadata(MCMMO.bredMetadataKey)) {
                baseXP *= ExperienceConfig.getInstance().getBredMobXpMultiplier();
            }

            baseXP *= 10;
        }

        if (baseXP != 0) {
            new AwardCombatXpTask(skillPlayer, skillType, baseXP, target, xpGainReason, hit).runTaskLater(MCMMO.p, 0);
        }
    }

    /**
     * Checks to see if an entity is currently invincible.
     *
     * @param entity The {@link LivingEntity} to check
     * @param eventDamage The damage from the event the entity is involved in
     * @return true if the entity is invincible, false otherwise
     */
    public static boolean isInvincible(LivingEntity entity, double eventDamage) {
        /*
         * So apparently if you do more damage to a LivingEntity than its last damage int you bypass the invincibility.
         * So yeah, this is for that.
         */
        return (entity.getNoDamageTicks() > entity.getMaximumNoDamageTicks() / 2.0F) && (eventDamage <= entity.getLastDamage());
    }

    /** Exclude the player's own tamed animals from combat abilities. */
    public static boolean isFriendlyPet(Player attacker, Tameable pet) {
        if (!pet.isTamed()) {
            return false;
        }
        AnimalTamer owner = pet.getOwner();
        return owner != null && attacker.getUniqueId().equals(owner.getUniqueId());
    }

    @Deprecated
    public static double callFakeDamageEvent(Entity attacker, Entity target, double damage) {
        return callFakeDamageEvent(attacker, target, DamageCause.ENTITY_ATTACK, new EnumMap<DamageModifier, Double>(ImmutableMap.of(DamageModifier.BASE, damage)));
    }

    @Deprecated
    public static double callFakeDamageEvent(Entity attacker, Entity target, DamageCause damageCause, double damage) {
        EntityDamageEvent damageEvent = attacker == null ? new FakeEntityDamageEvent(target, damageCause, damage) : new FakeEntityDamageByEntityEvent(attacker, target, damageCause, damage);
        MCMMO.p.getServer().getPluginManager().callEvent(damageEvent);

        if (damageEvent.isCancelled()) {
            return 0;
        }

        return damageEvent.getFinalDamage();
    }

    public static double callFakeDamageEvent(Entity attacker, Entity target, Map<DamageModifier, Double> modifiers) {
        return callFakeDamageEvent(attacker, target, DamageCause.ENTITY_ATTACK, modifiers);
    }

    public static double callFakeDamageEvent(Entity attacker, Entity target, double damage, Map<DamageModifier, Double> modifiers) {
        return callFakeDamageEvent(attacker, target, DamageCause.ENTITY_ATTACK, getScaledModifiers(damage, modifiers));
    }

    public static double callFakeDamageEvent(Entity attacker, Entity target, DamageCause cause, Map<DamageModifier, Double> modifiers) {
        EntityDamageEvent damageEvent = attacker == null ? new FakeEntityDamageEvent(target, cause, modifiers) : new FakeEntityDamageByEntityEvent(attacker, target, cause, modifiers);
        MCMMO.p.getServer().getPluginManager().callEvent(damageEvent);

        if (damageEvent.isCancelled()) {
            return 0;
        }

        return damageEvent.getFinalDamage();
    }

    private static Map<DamageModifier, Double> getScaledModifiers(double damage, Map<DamageModifier, Double> modifiers) {
        Map<DamageModifier, Double> scaledModifiers = new HashMap<DamageModifier, Double>();

        for (DamageModifier modifier : modifiers.keySet()) {
            if (modifier == DamageModifier.BASE) {
                scaledModifiers.put(modifier, damage);
                continue;
            }

            scaledModifiers.put(modifier, damage * modifiers.get(modifier));
        }

        return scaledModifiers;
    }

    public static EntityDamageByEntityEvent applyScaledModifiers(double initialDamage, double finalDamage, EntityDamageByEntityEvent event) {
        // No additional damage. A zero base with custom modifiers has no
        // meaningful scaling ratio and must not introduce NaN or infinity.
        if (initialDamage == finalDamage || initialDamage <= 0
                || !Double.isFinite(initialDamage) || !Double.isFinite(finalDamage)) {
            return event;
        }

        for (DamageModifier modifier : DamageModifier.values()) {
            if (!event.isApplicable(modifier)) {
                continue;
            }

            if (modifier == DamageModifier.BASE) {
                event.setDamage(modifier, finalDamage);
                continue;
            }

            event.setDamage(modifier, finalDamage / initialDamage * event.getDamage(modifier));
        }

        return event;
    }

    public static void handleHealthbars(Entity attacker, LivingEntity target, double damage) {
        if (!(attacker instanceof Player)) {
            return;
        }

        Player player = (Player) attacker;

        if (Misc.isNPCEntity(player) || Misc.isNPCEntity(target)) {
            return;
        }

        if (!UserManager.hasPlayerDataKey(player)) {
            return;
        }

        MobHealthbarUtils.handleMobHealthbars(player, target, damage);
    }
}
