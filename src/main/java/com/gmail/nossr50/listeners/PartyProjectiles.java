package com.gmail.nossr50.listeners;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.projectiles.ProjectileSource;

import com.gmail.nossr50.party.PartyManager;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.player.UserManager;
import com.google.common.collect.ImmutableSet;

/** Apply the normal party friendly-fire rule before a rod or splash can tag a player. */
final class PartyProjectiles {
    private static final Set<PotionEffectType> HARMFUL = ImmutableSet.of(
            PotionEffectType.HARM, PotionEffectType.POISON, PotionEffectType.SLOW,
            PotionEffectType.WEAKNESS, PotionEffectType.WITHER, PotionEffectType.CONFUSION,
            PotionEffectType.BLINDNESS, PotionEffectType.HUNGER, PotionEffectType.SLOW_DIGGING);

    // Only custom mixed potions need state between HIGHEST and MONITOR.
    private final Map<PotionSplashEvent, Map<Player, Double>> mixed = new IdentityHashMap<>();

    static boolean protectedTarget(ProjectileSource source, Player target) {
        if (!(source instanceof Player) || target.equals(source)) {
            return false;
        }
        Player shooter = (Player) source;
        return UserManager.hasPlayerDataKey(shooter) && UserManager.hasPlayerDataKey(target)
                && (PartyManager.inSameParty(shooter, target) || PartyManager.areAllies(shooter, target))
                && !(Permissions.friendlyFire(shooter) && Permissions.friendlyFire(target));
    }

    void filter(PotionSplashEvent event) {
        ProjectileSource shooter = event.getPotion().getShooter();
        if (!(shooter instanceof Player) || !UserManager.hasPlayerDataKey((Player) shooter)
                || !UserManager.getPlayer((Player) shooter).inParty()) {
            return;
        }

        // 1.8 reports only the base potion in getEffects(), while the server
        // applies custom effects instead when present. Check both for combat.
        PotionMeta meta = (PotionMeta) event.getPotion().getItem().getItemMeta();
        Collection<PotionEffect> base = event.getPotion().getEffects();
        Collection<PotionEffect> effects = meta.hasCustomEffects() ? meta.getCustomEffects() : base;
        if (!hasHarmfulEffect(base) && (effects == base || !hasHarmfulEffect(effects))) {
            return;
        }
        boolean beneficial = false;
        for (PotionEffect effect : effects) {
            if (!HARMFUL.contains(effect.getType())) {
                beneficial = true;
                break;
            }
        }
        for (LivingEntity entity : event.getAffectedEntities()) {
            if (entity instanceof Player && protectedTarget(shooter, (Player) entity)) {
                double intensity = event.getIntensity(entity);
                if (beneficial && intensity > 0) {
                    mixed.computeIfAbsent(event, key -> new IdentityHashMap<>()).put((Player) entity, intensity);
                }
                event.setIntensity(entity, 0);
            }
        }
    }

    private static boolean hasHarmfulEffect(Collection<PotionEffect> effects) {
        for (PotionEffect effect : effects) {
            if (HARMFUL.contains(effect.getType())) {
                return true;
            }
        }
        return false;
    }

    // Bukkit exposes a single intensity per target, shared by every effect.
    // Restore just the beneficial part after other plugins can cancel the splash.
    void finish(PotionSplashEvent event) {
        Map<Player, Double> protectedPlayers = mixed.remove(event);
        if (protectedPlayers == null || event.isCancelled()) {
            return;
        }
        PotionMeta meta = (PotionMeta) event.getPotion().getItem().getItemMeta();
        for (Map.Entry<Player, Double> entry : protectedPlayers.entrySet()) {
            Player player = entry.getKey();
            if (!player.isOnline() || player.isDead() || event.getIntensity(player) > 0) {
                continue;
            }
            for (PotionEffect effect : meta.getCustomEffects()) {
                if (!HARMFUL.contains(effect.getType())) {
                    applyBenefit(player, effect, entry.getValue());
                }
            }
        }
    }

    private static void applyBenefit(Player player, PotionEffect effect, double intensity) {
        PotionEffectType type = effect.getType();
        int amplifier = effect.getAmplifier();
        if (type.equals(PotionEffectType.HEAL)) {
            double amount = Math.round(intensity * (4 << amplifier));
            EntityRegainHealthEvent heal = new EntityRegainHealthEvent(player, amount, RegainReason.MAGIC);
            player.getServer().getPluginManager().callEvent(heal);
            if (!heal.isCancelled() && !player.isDead() && heal.getAmount() > 0) {
                player.setHealth(Math.min(player.getMaxHealth(), player.getHealth() + heal.getAmount()));
            }
            return;
        }

        int duration = (int) Math.round(intensity * effect.getDuration());
        if (duration <= 20 && !type.isInstant()) {
            return;
        }
        for (PotionEffect current : player.getActivePotionEffects()) {
            if (current.getType().equals(type) && (current.getAmplifier() > amplifier
                    || (current.getAmplifier() == amplifier && current.getDuration() >= duration))) {
                return;
            }
        }
        player.addPotionEffect(new PotionEffect(type, duration, amplifier, effect.isAmbient(), effect.hasParticles()), true);
    }
}
