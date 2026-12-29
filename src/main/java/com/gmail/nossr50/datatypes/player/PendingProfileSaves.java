package com.gmail.nossr50.datatypes.player;

import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;

/**
 * Keeps detached profiles reachable while logout and offline edits are waiting to save.
 * Do not hold a storage lock when draining. The profile serializes competing writers.
 */
public final class PendingProfileSaves {
    private static final Map<UUID, String> connected = new ConcurrentHashMap<>();
    private static final Set<PlayerProfile> queued = ConcurrentHashMap.newKeySet();

    private PendingProfileSaves() {}

    public static void connected(UUID uuid, String name) {
        connected.put(uuid, name);
    }

    public static void disconnected(UUID uuid) {
        connected.remove(uuid);
    }

    /** The database purge can run off-thread, so it must not iterate Bukkit's player collection. */
    public static void visitProtected(BiConsumer<String, UUID> visitor) {
        connected.forEach((uuid, name) -> visitor.accept(name, uuid));
        queued.forEach(profile -> visitor.accept(profile.getPlayerName(), profile.getUniqueId()));
    }

    public static void queue(PlayerProfile profile) {
        queued.add(profile);
    }

    static void complete(PlayerProfile profile) {
        queued.remove(profile);
    }

    public static boolean flush(String name, UUID id) {
        return flush(name, id, false);
    }

    public static boolean flushAll() {
        return flush(null, null, true);
    }

    private static boolean flush(String name, UUID id, boolean all) {
        if (queued.isEmpty()) return true;
        boolean success = true;
        for (PlayerProfile profile : queued) {
            if (!all && !(id != null && id.equals(profile.getUniqueId()))
                    && !(name != null && name.equalsIgnoreCase(profile.getPlayerName()))) continue;
            try {
                if (!profile.saveChecked()) success = false;
            } catch (RuntimeException failure) {
                success = false;
                MCMMO.p.getLogger().log(Level.SEVERE, LocaleLoader.getString(
                        "Console.Profile.SaveFailed", profile.getPlayerName(), profile.getUniqueId()), failure);
            }
        }
        return success;
    }
}
