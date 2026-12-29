package com.gmail.nossr50.util.player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.logging.Level;
import java.util.concurrent.atomic.AtomicLong;

import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PendingProfileSaves;

import com.google.common.collect.ImmutableList;

public final class UserManager {

    private static final AtomicLong profileGeneration = new AtomicLong();

    private UserManager() {}

    /** Tasks tied to an earlier data set cannot install a result after a conversion. */
    public static long profileGeneration() {
        return profileGeneration.get();
    }

    static void invalidateProfileLoads() {
        profileGeneration.incrementAndGet();
    }

    /**
     * Track a new user.
     *
     * @param skillPlayer the player profile to start tracking
     */
    public static void track(McMMOPlayer skillPlayer) {
        Player player = skillPlayer.getPlayer();
        player.setMetadata(MCMMO.playerDataKey, new FixedMetadataValue(MCMMO.p, skillPlayer));
        PendingProfileSaves.connected(player.getUniqueId(), player.getName());
    }

    /**
     * Remove a user.
     *
     * @param player The Player object
     */
    public static void remove(Player player) {
        McMMOPlayer tracked = getPlayerIfLoaded(player);
        if (tracked != null) {
            tracked.cancelSkillTasks();
            PendingProfileSaves.disconnected(player.getUniqueId());
        }
        player.removeMetadata(MCMMO.playerDataKey, MCMMO.p);
    }

    /**
     * Clear all users.
     */
    public static void clearAll() {
        invalidateProfileLoads();
        for (Player player : MCMMO.p.getServer().getOnlinePlayers()) {
            remove(player);
        }
    }

    /**
     * Save all users ON THIS THREAD.
     */
    public static void saveAll() {
        saveAllChecked();
    }

    /** Attempt every loaded profile even if one failed. A conversion requires every save. */
    public static boolean saveAllChecked() {
        boolean complete = true;
        ImmutableList<Player> onlinePlayers = ImmutableList.copyOf(MCMMO.p.getServer().getOnlinePlayers());
        MCMMO.p.debug("Saving MCMMO players... (" + onlinePlayers.size() + ")");

        for (Player player : onlinePlayers) {
            try {
                McMMOPlayer tracked = getPlayerIfLoaded(player);
                if (tracked == null || !tracked.getProfile().saveChecked()) complete = false;
            } catch (RuntimeException ex) {
                complete = false;
                MCMMO.p.getLogger().log(Level.SEVERE, LocaleLoader.getString(
                        "Console.Profile.SaveFailed", player.getName(), player.getUniqueId()), ex);
            }
        }
        // Bukkit may cancel queued tasks as soon as the plugin is disabled.
        return PendingProfileSaves.flushAll() && complete;
    }

    public static Collection<McMMOPlayer> getPlayers() {
        Collection<McMMOPlayer> playerCollection = new ArrayList<McMMOPlayer>();

        for (Player player : MCMMO.p.getServer().getOnlinePlayers()) {
            McMMOPlayer tracked = getPlayerIfLoaded(player);
            if (tracked != null) playerCollection.add(tracked);
        }

        return playerCollection;
    }

    /**
     * Get the McMMOPlayer of a player by name.
     *
     * @param playerName The name of the player whose McMMOPlayer to retrieve
     * @return the player's McMMOPlayer object
     */
    public static McMMOPlayer getPlayer(String playerName) {
        return retrieveMcMMOPlayer(playerName, false);
    }

    public static McMMOPlayer getOfflinePlayer(OfflinePlayer player) {
        return player == null ? null : getPlayerIfLoaded(player.getPlayer());
    }

    public static McMMOPlayer getOfflinePlayer(String playerName) {
        return retrieveMcMMOPlayer(playerName, true);
    }

    public static McMMOPlayer getPlayer(Player player) {
        return getPlayerIfLoaded(player);
    }

    /** Metadata slots are shared across plugins and can outlive a previous connection. */
    public static McMMOPlayer getPlayerIfLoaded(Player player) {
        if (player == null) return null;
        for (MetadataValue slot : player.getMetadata(MCMMO.playerDataKey)) {
            if (slot.getOwningPlugin() != MCMMO.p) continue;
            Object value = slot.value();
            if (value instanceof McMMOPlayer) {
                McMMOPlayer tracked = (McMMOPlayer) value;
                if (tracked.getPlayer() == player && tracked.getProfile().isLoaded()) return tracked;
            }
        }
        return null;
    }

    private static McMMOPlayer retrieveMcMMOPlayer(String playerName, boolean offlineValid) {
        Player player = MCMMO.p.getServer().getPlayerExact(playerName);

        if (player == null) {
            if (!offlineValid) {
                MCMMO.p.getLogger().warning(LocaleLoader.getString("Console.Profile.Missing", playerName));
            }

            return null;
        }

        return getPlayer(player);
    }

    public static boolean hasPlayerDataKey(Entity entity) {
        return entity instanceof Player && getPlayerIfLoaded((Player) entity) != null;
    }
}
