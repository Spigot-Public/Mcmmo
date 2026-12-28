package com.gmail.nossr50.runnables.items;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.player.UserManager;

/** Main-thread bookkeeping shared by party and Wing teleports. */
public abstract class TeleportWarmup extends BukkitRunnable {
    private static final Map<UUID, TeleportWarmup> active = new HashMap<>();
    protected final McMMOPlayer requester;
    protected final Location origin;
    private final int generation;

    protected TeleportWarmup(McMMOPlayer requester) {
        this.requester = requester;
        origin = requester.getTeleportCommenceLocation();
        generation = requester.getTeleportGeneration();
    }

    public final void begin(long seconds) {
        if (seconds <= 0) {
            run();
            return;
        }
        Player player = requester.getPlayer();
        runTaskLater(mcMMO.p, 20L * seconds);
        active.put(player.getUniqueId(), this);
        player.sendMessage(LocaleLoader.getString("Teleport.Commencing", seconds));
    }

    public static void moved(Player player, Location to) {
        if (active.isEmpty()) return;
        TeleportWarmup task = active.get(player.getUniqueId());
        if (task != null && task.outside(to)) {
            task.stop();
            player.sendMessage(LocaleLoader.getString("Teleport.Cancelled"));
        }
    }

    public static void invalidate(Player player) {
        if (UserManager.hasPlayerDataKey(player)) UserManager.getPlayer(player).invalidateTeleports();
        TeleportWarmup task = active.get(player.getUniqueId());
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
    public final void run() {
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

    protected final boolean stillHere() {
        return generation == requester.getTeleportGeneration() && !outside(requester.getPlayer().getLocation());
    }

    protected abstract void complete(Player player);
}
