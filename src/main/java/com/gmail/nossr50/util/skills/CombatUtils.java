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
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.runnables.skills.AwardCombatXpTask;
import com.gmail.nossr50.runnables.skills.BleedTimerTask;
import com.gmail.nossr50.skills.acrobatics.AcrobaticsManager;
import com.gmail.nossr50.skills.archery.ArcheryManager;
import com.gmail.nossr50.skills.axes.AxesManager;
import com.gmail.nossr50.skills.swords.Swords;
import com.gmail.nossr50.skills.swords.SwordsManager;
import com.gmail.nossr50.skills.taming.TamingManager;
import com.gmail.nossr50.skills.unarmed.UnarmedManager;
import com.gmail.nossr50.util.EventUtils;
import com.gmail.nossr50.util.ItemUtils;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.MobHealthbarUtils;
import com.gmail.nossr50.util.player.UserManager;
import com.google.common.collect.ImmutableMap;

public final class CombatUtils {
    private CombatUtils() {}

    private static void processSwordCombat(LivingEntity target, Player player, EntityDamageByEntityEvent event) {
        McMMOPlayer skillPlayer = UserManager.getPlayer(player);
        SwordsManager swordsManager = skillPlayer.getSwordsManager();
        double initialDamage = event.getDamage();

        if (swordsManager.canActivateAbility()) {
            skillPlayer.checkAbilityActivation(SkillType.SWORDS);
        }

        if (swordsManager.canUseBleed()) {
            swordsManager.bleedCheck(target);
        }

        if (swordsManager.canUseSerratedStrike()) {
            swordsManager.serratedStrikes(target, initialDamage, getModifiers(event));
        }

        startGainXp(skillPlayer, target, SkillType.SWORDS, 1.0, event);
    }

    private static void processAxeCombat(LivingEntity target, Player player, EntityDamageByEntityEvent event) {
        double initialDamage = event.getDamage();
        double finalDamage = initialDamage;

        McMMOPlayer skillPlayer = UserManager.getPlayer(player);
        AxesManager axesManager = skillPlayer.getAxesManager();

        if (axesManager.canActivateAbility()) {
            skillPlayer.checkAbilityActivation(SkillType.AXES);
        }

        if (axesManager.canUseAxeMastery()) {
            finalDamage += axesManager.axeMastery();
        }

        if (axesManager.canCriticalHit(target)) {
            finalDamage += axesManager.criticalHit(target, initialDamage);
        }

        if (axesManager.canImpact(target)) {
            axesManager.impactCheck(target);
        }
        else if (axesManager.canGreaterImpact(target)) {
            finalDamage += axesManager.greaterImpact(target);
        }

        if (axesManager.canUseSkullSplitter(target)) {
            axesManager.skullSplitterCheck(target, initialDamage, getModifiers(event));
        }

        applyScaledModifiers(initialDamage, finalDamage, event);
        startGainXp(skillPlayer, target, SkillType.AXES, 1.0, event);
    }

    private static void processUnarmedCombat(LivingEntity target, Player player, EntityDamageByEntityEvent event) {
        double initialDamage = event.getDamage();
        double finalDamage = initialDamage;

        McMMOPlayer skillPlayer = UserManager.getPlayer(player);
        UnarmedManager unarmedManager = skillPlayer.getUnarmedManager();

        if (unarmedManager.canActivateAbility()) {
            skillPlayer.checkAbilityActivation(SkillType.UNARMED);
        }

        if (unarmedManager.canUseIronArm()) {
            finalDamage += unarmedManager.ironArm();
        }

        if (unarmedManager.canUseBerserk()) {
            finalDamage += unarmedManager.berserkDamage(initialDamage);
        }

        if (unarmedManager.canDisarm(target)) {
            unarmedManager.disarmCheck((Player) target);
        }

        applyScaledModifiers(initialDamage, finalDamage, event);
        startGainXp(skillPlayer, target, SkillType.UNARMED, 1.0, event);
    }

    private static void processTamingCombat(LivingEntity target, Player master, Wolf wolf, EntityDamageByEntityEvent event) {
        double initialDamage = event.getDamage();
        double finalDamage = initialDamage;

        McMMOPlayer skillPlayer = UserManager.getPlayer(master);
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
        startGainXp(skillPlayer, target, SkillType.TAMING, 1.0, event);
    }

    private static void processArcheryCombat(LivingEntity target, Player player, EntityDamageByEntityEvent event, Arrow arrow) {
        double initialDamage = event.getDamage();
        double finalDamage = initialDamage;

        McMMOPlayer skillPlayer = UserManager.getPlayer(player);
        ArcheryManager archeryManager = skillPlayer.getArcheryManager();

        if (archeryManager.canSkillShot()) {
            finalDamage += archeryManager.skillShot(initialDamage);
        }

        if (archeryManager.canDaze(target)) {
            finalDamage += archeryManager.daze((Player) target);
        }

        if (!arrow.hasMetadata(MCMMO.infiniteArrowKey) && archeryManager.canRetrieveArrows()) {
            archeryManager.retrieveArrows(target);
        }

        archeryManager.distanceXpBonus(target, arrow);

        applyScaledModifiers(initialDamage, finalDamage, event);
        if (arrow.hasMetadata(MCMMO.bowForceKey)) {
            startGainXp(skillPlayer, target, SkillType.ARCHERY, arrow.getMetadata(MCMMO.bowForceKey).get(0).asDouble(), event);
        }
    }

    /**
     * Apply combat modifiers and process and XP gain.
     *
     * @param event The event to run the combat checks on.
     */
    public static void processCombatAttack(EntityDamageByEntityEvent event, Entity attacker, LivingEntity target) {
        if (event.isCancelled()) {
            return;
        }
        Entity damager = event.getDamager();
        EntityType entityType = damager.getType();

        if (attacker instanceof Player && entityType == EntityType.PLAYER) {
            Player player = (Player) attacker;

            if (!UserManager.hasPlayerDataKey(player)) {
                return;
            }

            ItemStack heldItem = player.getItemInHand();

            if (target instanceof Tameable) {
                if (heldItem.getType() == Material.BONE && SkillType.TAMING.getPermissions(player)) {
                    TamingManager tamingManager = UserManager.getPlayer(player).getTamingManager();

                    if (tamingManager.canUseBeastLore()) {
                        tamingManager.beastLore(target);
                        event.setCancelled(true);
                        return;
                    }
                }

                if (isFriendlyPet(player, (Tameable) target)) {
                    return;
                }
            }

            // The attacker's disabled skill must not suppress the defender's
            // independently enabled Dodge or Counter Attack.
            if (ItemUtils.isSword(heldItem)) {
                if (SkillType.SWORDS.shouldProcess(target) && SkillType.SWORDS.getPermissions(player)) {
                    processSwordCombat(target, player, event);
                }
            }
            else if (ItemUtils.isAxe(heldItem)) {
                if (SkillType.AXES.shouldProcess(target) && SkillType.AXES.getPermissions(player)) {
                    processAxeCombat(target, player, event);
                }
            }
            else if (ItemUtils.isUnarmed(heldItem)) {
                if (SkillType.UNARMED.shouldProcess(target) && SkillType.UNARMED.getPermissions(player)) {
                    processUnarmedCombat(target, player, event);
                }
            }
        }

        else if (entityType == EntityType.WOLF) {
            Wolf wolf = (Wolf) damager;
            AnimalTamer tamer = wolf.getOwner();

            if (tamer != null && tamer instanceof Player && SkillType.TAMING.shouldProcess(target)) {
                Player master = (Player) tamer;

                if (UserManager.hasPlayerDataKey(master) && !Misc.isNPCEntity(master) && SkillType.TAMING.getPermissions(master)) {
                    processTamingCombat(target, master, wolf, event);
                }
            }
        }
        else if (entityType == EntityType.ARROW) {
            Arrow arrow = (Arrow) damager;
            ProjectileSource projectileSource = arrow.getShooter();

            // Deflect belongs to the defender's Unarmed skill. Skeleton
            // arrows use PvE and player arrows use PvP regardless of Archery.
            if (target instanceof Player && projectileSource instanceof LivingEntity
                    && SkillType.UNARMED.shouldProcess((LivingEntity) projectileSource)
                    && !Misc.isNPCEntity((LivingEntity) projectileSource) && UserManager.hasPlayerDataKey(target)
                    && SkillType.UNARMED.getPermissions((Player) target)) {
                UnarmedManager unarmed = UserManager.getPlayer((Player) target).getUnarmedManager();
                if (unarmed.canDeflect() && unarmed.deflectCheck()) {
                    event.setCancelled(true);
                    return;
                }
            }

            if (projectileSource instanceof Player && UserManager.hasPlayerDataKey((Player) projectileSource)) {
                Player player = (Player) projectileSource;

                if (!Misc.isNPCEntity(player) && SkillType.ARCHERY.shouldProcess(target) && SkillType.ARCHERY.getPermissions(player)) {
                    processArcheryCombat(target, player, event, arrow);
                }

                if (target.getType() != EntityType.CREEPER && !Misc.isNPCEntity(player)
                        && SkillType.TAMING.shouldProcess(target) && SkillType.TAMING.getPermissions(player)) {
                    McMMOPlayer skillPlayer = UserManager.getPlayer(player);
                    TamingManager tamingManager = skillPlayer.getTamingManager();
                    tamingManager.attackTarget(target);
                }
            }
        }

        if (target instanceof Player) {
            if (Misc.isNPCEntity(target)) {
                return;
            }

            Player player = (Player) target;
            if (!UserManager.hasPlayerDataKey(player)) {
                return;
            }
            McMMOPlayer skillPlayer = UserManager.getPlayer(player);
            AcrobaticsManager acrobaticsManager = skillPlayer.getAcrobaticsManager();

            if (SkillType.ACROBATICS.getPermissions(player) && acrobaticsManager.canDodge(attacker)) {
                event.setDamage(acrobaticsManager.dodgeCheck(event.getDamage()));
            }

            if (ItemUtils.isSword(player.getItemInHand())) {
                if (!SkillType.SWORDS.shouldProcess(attacker) || !SkillType.SWORDS.getPermissions(player)) {
                    return;
                }

                SwordsManager swordsManager = skillPlayer.getSwordsManager();

                if (swordsManager.canUseCounterAttack(damager)) {
                    swordsManager.counterAttackChecks((LivingEntity) damager, event.getDamage());
                }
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

    /**
     * Apply Area-of-Effect ability actions.
     *
     * @param attacker The attacking player
     * @param target The defending entity
     * @param damage The initial damage amount
     * @param type The type of skill being used
     */
    public static void applyAbilityAoE(Player attacker, LivingEntity target, double damage, Map<DamageModifier, Double> modifiers, SkillType type) {
        if (!type.shouldProcess(target)) {
            return;
        }
        int numberOfTargets = getTier(attacker.getItemInHand()); // The higher the weapon tier, the more targets you hit
        double damageAmount = Math.max(damage, 1);

        for (Entity entity : target.getNearbyEntities(2.5, 2.5, 2.5)) {
            if (numberOfTargets <= 0) {
                break;
            }

            // Check the individual target before even firing the PvP damage probe.
            if (!(entity instanceof LivingEntity) || !type.shouldProcess(entity)
                    || Misc.isNPCEntity(entity) || !shouldBeAffected(attacker, entity)) {
                continue;
            }

            LivingEntity livingEntity = (LivingEntity) entity;
            if (livingEntity.isDead()) continue;

            // Probe the actual amount once. A cancelled hit must not apply
            // bleeding, display a hit, or consume a slot in the target limit.
            double allowed = callFakeDamageEvent(attacker, livingEntity, DamageCause.ENTITY_ATTACK, damageAmount);
            if (!(allowed > 0) || !Double.isFinite(allowed) || livingEntity.isDead()) continue;
            EventUtils.callFakeArmSwingEvent(attacker);

            switch (type) {
                case SWORDS:
                    if (entity instanceof Player) {
                        ((Player) entity).sendMessage(LocaleLoader.getString("Swords.Combat.SS.Struck"));
                    }

                    BleedTimerTask.add(livingEntity, Swords.serratedStrikesBleedTicks);
                    break;

                case AXES:
                    if (entity instanceof Player) {
                        ((Player) entity).sendMessage(LocaleLoader.getString("Axes.Combat.SS.Struck"));
                    }

                    break;

                default:
                    break;
            }

            livingEntity.damage(allowed);
            numberOfTargets--;
        }
    }

    public static void startGainXp(McMMOPlayer skillPlayer, LivingEntity target, SkillType skillType) {
        startGainXp(skillPlayer, target, skillType, 1.0, null);
    }

    /**
     * Start the task that gives combat XP.
     *
     * @param skillPlayer The attacking player
     * @param target The defending entity
     * @param skillType The skill being used
     */
    private static void startGainXp(McMMOPlayer skillPlayer, LivingEntity target, SkillType skillType, double multiplier, EntityDamageEvent hit) {
        if (!skillType.shouldProcess(target)) {
            return;
        }
        double baseXP = 0;
        // Keep a wolf's existing Taming XP source. Weapon skills classify
        // tamed targets consistently with their PvP/PvE ability checks.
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

        baseXP *= multiplier;

        if (baseXP != 0) {
            new AwardCombatXpTask(skillPlayer, skillType, baseXP, target, xpGainReason, hit).runTaskLater(MCMMO.p, 0);
        }
    }

    /**
     * Check to see if the given LivingEntity should be affected by a combat ability.
     *
     * @param player The attacking Player
     * @param entity The defending Entity
     * @return true if the Entity should be damaged, false otherwise.
     */
    private static boolean shouldBeAffected(Player player, Entity entity) {
        if (entity instanceof Player) {
            Player defender = (Player) entity;

            if (!defender.getWorld().getPVP() || defender == player || !UserManager.hasPlayerDataKey(defender)
                    || UserManager.getPlayer(defender).getGodMode()) {
                return false;
            }

            // Vanished players should not be able to get hit by AoE effects
            if (!player.canSee(defender)) {
                return false;
            }

        }
        else if (entity instanceof Tameable && isFriendlyPet(player, (Tameable) entity)) {
            return false;
        }

        return true;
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

    private static Map<DamageModifier, Double> getModifiers(EntityDamageEvent event) {
        Map<DamageModifier, Double> modifiers = new HashMap<DamageModifier, Double>();
        for (DamageModifier modifier : DamageModifier.values()) {
            modifiers.put(modifier, event.getDamage(modifier));
        }

        return modifiers;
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

    /**
     * Get the upgrade tier of the item in hand.
     *
     * @param inHand The item to check the tier of
     * @return the tier of the item
     */
    private static int getTier(ItemStack inHand) {
        int tier = 0;

        if (ItemUtils.isWoodTool(inHand)) {
            tier = 1;
        }
        else if (ItemUtils.isStoneTool(inHand)) {
            tier = 2;
        }
        else if (ItemUtils.isIronTool(inHand)) {
            tier = 3;
        }
        else if (ItemUtils.isGoldTool(inHand)) {
            tier = 1;
        }
        else if (ItemUtils.isDiamondTool(inHand)) {
            tier = 4;
        }
        else if (MCMMO.getModManager().isCustomTool(inHand)) {
            tier = MCMMO.getModManager().getTool(inHand).getTier();
        }

        return tier;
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
