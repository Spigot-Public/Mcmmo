package com.gmail.nossr50.skills.taming;

import java.lang.reflect.Array;
import java.lang.reflect.Method;
import java.util.logging.Level;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.plugin.Plugin;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.util.player.UserManager;

/** Apply the owner's PvP rules to a tamed wolf, which 1.8 plugins can treat as a monster. */
public final class WolfProtection {
    private static Plugin guardPlugin;
    private static Plugin factionsPlugin;
    private static Guard guard;
    private static Factions factions;
    private static long lastWarning;

    private WolfProtection() {}

    /** Only called on the main thread for owned wolf PvP and active Gore ticks. */
    public static boolean allows(Player owner, Player target, Wolf wolf) {
        if (owner == null || !owner.isOnline() || owner.equals(target) || owner.getWorld() != target.getWorld()
                || !target.getWorld().getPVP() || (wolf != null && wolf.getWorld() != target.getWorld())) {
            return false;
        }
        if (UserManager.hasPlayerDataKey(target) && UserManager.getPlayer(target).getGodMode()) {
            return false;
        }
        try {
            Plugin wg = Bukkit.getPluginManager().getPlugin("WorldGuard");
            Plugin fac = Bukkit.getPluginManager().getPlugin("Factions");
            if ((wg != guardPlugin || fac != factionsPlugin) && lastWarning != 0
                    && System.nanoTime() - lastWarning < 60_000_000_000L) {
                // Avoid rediscovering a missing API on every targeting attempt.
                return false;
            }
            if (wg != guardPlugin) {
                guard = wg == null ? null : new Guard(wg);
                guardPlugin = wg;
            }
            if (fac != factionsPlugin) {
                factions = fac == null ? null : new Factions(fac);
                factionsPlugin = fac;
            }
            if (guard != null && (!wg.isEnabled() || !guard.allows(owner, owner.getLocation())
                    || !guard.allows(owner, target.getLocation())
                    || (wolf != null && !guard.allows(owner, wolf.getLocation())))) {
                return false;
            }
            return factions == null || (fac.isEnabled() && factions.allows(owner, target, wolf));
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            long now = System.nanoTime();
            if (lastWarning == 0 || now - lastWarning > 60_000_000_000L) {
                lastWarning = now;
                MCMMO.p.getLogger().log(Level.WARNING, LocaleLoader.getString("Console.Taming.ProtectionFailed"), failure);
            }
            return false;
        }
    }

    private static final class Guard {
        private final Object query;
        private final Object flags;
        private final Method state;

        Guard(Plugin plugin) throws ReflectiveOperationException {
            ClassLoader loader = plugin.getClass().getClassLoader();
            Object container = plugin.getClass().getMethod("getRegionContainer").invoke(plugin);
            query = container.getClass().getMethod("createQuery").invoke(container);
            String base = "com.sk89q.worldguard.protection.flags.";
            flags = Array.newInstance(loader.loadClass(base + "StateFlag"), 1);
            Array.set(flags, 0, loader.loadClass(base + "DefaultFlag").getField("PVP").get(null));
            state = query.getClass().getMethod("queryState", Location.class, Player.class, flags.getClass());
        }

        boolean allows(Player actor, Location location) throws ReflectiveOperationException {
            Enum<?> value = (Enum<?>) state.invoke(query, location, actor, flags);
            return value == null || !"DENY".equals(value.name());
        }
    }

    private static final class Factions {
        private final Object engine;
        private final Method canCombat;
        private final Object board;
        private final Method position;
        private final Method at;
        private final Method flag;

        Factions(Plugin plugin) throws ReflectiveOperationException {
            ClassLoader loader = plugin.getClass().getClassLoader();
            String base = "com.massivecraft.factions.";
            Class<?> type = loader.loadClass(base + "engine.EngineCanCombatHappen");
            engine = type.getMethod("get").invoke(null);
            canCombat = type.getMethod("canCombatDamageHappen", EntityDamageByEntityEvent.class, boolean.class);
            Class<?> boardType = loader.loadClass(base + "entity.BoardColl");
            board = boardType.getMethod("get").invoke(null);
            Plugin core = Bukkit.getPluginManager().getPlugin("MassiveCore");
            if (core == null || !core.isEnabled()) {
                throw new IllegalStateException("Wolf PvP requires MassiveCore when the Factions hook is present.");
            }
            Class<?> ps = core.getClass().getClassLoader().loadClass("com.massivecraft.massivecore.ps.PS");
            position = ps.getMethod("valueOf", Location.class);
            at = boardType.getMethod("getFactionAt", ps);
            flag = at.getReturnType().getMethod("getFlag", String.class);
        }

        @SuppressWarnings("deprecation")
        boolean allows(Player owner, Player target, Wolf wolf) throws ReflectiveOperationException {
            // Directly ask the combat engine about alliances and both players' land.
            // Never dispatch a second damage event, tag players or notify the owner.
            EntityDamageByEntityEvent check = new EntityDamageByEntityEvent(owner, target, DamageCause.ENTITY_ATTACK, 0D);
            if (!Boolean.TRUE.equals(canCombat.invoke(engine, check, false)) || check.isCancelled()) {
                return false;
            }
            if (wolf != null) {
                Location here = wolf.getLocation();
                if (!sameChunk(here, owner.getLocation()) && !sameChunk(here, target.getLocation())) {
                    Object territory = at.invoke(board, position.invoke(null, here));
                    return Boolean.TRUE.equals(flag.invoke(territory, "pvp"));
                }
            }
            return true;
        }

        private static boolean sameChunk(Location a, Location b) {
            return (a.getBlockX() >> 4) == (b.getBlockX() >> 4) && (a.getBlockZ() >> 4) == (b.getBlockZ() >> 4);
        }
    }
}
