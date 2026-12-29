package com.gmail.nossr50.runnables.items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.CommandMessages;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.ChimaeraWing;
import com.gmail.nossr50.util.CombatAccess;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.SkillUtils;

/** One pending Chimaera Wing per player. Accessed on the server thread. */
public final class ChimaeraWingWarmup extends BukkitRunnable {
    private static final Map<UUID, ChimaeraWingWarmup> active = new HashMap<>();
    private final McMMOPlayer requester;
    private final Location origin;
    private final int generation;
    private final int slot;

    public ChimaeraWingWarmup(McMMOPlayer requester) {
        this.requester = requester;
        origin = requester.getTeleportCommenceLocation();
        generation = requester.getTeleportGeneration();
        slot = requester.getPlayer().getInventory().getHeldItemSlot();
    }

    public void begin(long seconds) {
        if (seconds <= 0) {
            run();
            return;
        }
        Player player = requester.getPlayer();
        runTaskLater(MCMMO.p, 20L * seconds);
        active.put(player.getUniqueId(), this);
        player.sendMessage(LocaleLoader.getString("Teleport.Commencing", seconds));
    }

    public static void moved(Player player, Location to) {
        if (active.isEmpty()) return;
        ChimaeraWingWarmup task = active.get(player.getUniqueId());
        if (task != null && task.outside(to)) {
            task.stop();
            player.sendMessage(LocaleLoader.getString("Teleport.Cancelled"));
        }
    }

    public static void invalidate(Player player) {
        if (UserManager.hasPlayerDataKey(player)) UserManager.getPlayer(player).invalidateTeleports();
        ChimaeraWingWarmup task = active.get(player.getUniqueId());
        if (task != null) task.stop();
    }

    private boolean outside(Location to) {
        return to == null || origin.getWorld() != to.getWorld() || origin.distanceSquared(to) > 1.0;
    }

    private void stop() {
        active.remove(requester.getPlayer().getUniqueId(), this);
        if (requester.getTeleportCommenceLocation() == origin) requester.setTeleportCommenceLocation(null);
        cancel();
    }

    @Override
    public void run() {
        Player player = requester.getPlayer();
        // Stop tracking before our own Bukkit teleport fires a movement event.
        active.remove(player.getUniqueId(), this);
        if (origin == null || requester.getTeleportCommenceLocation() != origin) return;
        try {
            if (!player.isOnline() || player.isDead() || !UserManager.hasPlayerDataKey(player)
                    || UserManager.getPlayer(player) != requester) return;
            if (!stillHere()) {
                player.sendMessage(LocaleLoader.getString("Teleport.Cancelled"));
                return;
            }
            complete(player);
        }
        finally {
            if (requester.getTeleportCommenceLocation() == origin) requester.setTeleportCommenceLocation(null);
        }
    }

    private boolean stillHere() {
        return generation == requester.getTeleportGeneration() && !outside(requester.getPlayer().getLocation());
    }

    private void complete(Player player) {
        if (!Config.getInstance().getChimaeraEnabled()) return;
        if (!Permissions.chimaeraWing(player)) {
            CommandMessages.noPermission(player);
            return;
        }
        if (CombatAccess.blocked(player)) {
            return;
        }
        long recentlyHurt = requester.getRecentlyHurt();
        int hurtCooldown = Config.getInstance().getChimaeraRecentlyHurtCooldown();

        if (hurtCooldown > 0) {
            int timeRemaining = SkillUtils.calculateTimeLeft(recentlyHurt * Misc.TIME_CONVERSION_FACTOR, hurtCooldown, player);

            if (timeRemaining > 0) {
                player.sendMessage(LocaleLoader.getString("Item.Injured.Wait", timeRemaining));
                return;
            }
        }

        ChimaeraWing.chimaeraExecuteTeleport(requester, origin, slot);
    }
}
