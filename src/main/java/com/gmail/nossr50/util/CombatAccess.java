package com.gmail.nossr50.util;

import java.lang.reflect.Method;
import java.util.UUID;
import java.util.logging.Level;

import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.locale.LocaleLoader;

/** Read the optional MineageCombat service on demand, including after a plugin restart. */
public final class CombatAccess {
    private static final String SERVICE = "net.mineage.combat.api.CombatApi";
    private static boolean warned;

    private CombatAccess() {}

    /** Only the player initiating this check receives a denial. A solo teleport has no other player. */
    public static boolean blocked(Player actor, Player other) {
        Plugin plugin = actor.getServer().getPluginManager().getPlugin("MineageCombat");
        if (plugin == null || !plugin.isEnabled()) {
            return false;
        }

        try {
            boolean tagged = tagged(plugin, actor.getUniqueId(), other == null ? null : other.getUniqueId());
            warned = false;
            if (!tagged) {
                return false;
            }
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            if (!warned) {
                warned = true;
                mcMMO.p.getLogger().log(Level.WARNING,
                        "Cannot check MineageCombat tags. Blocking party and Chimaera Wing teleports until the service is available.", failure);
            }
        }

        actor.sendMessage(LocaleLoader.getString("Teleport.Cancelled"));
        return true;
    }

    // Use the API registered by this plugin, without bundling a second copy of its classes.
    static boolean tagged(Plugin plugin, UUID actor, UUID other) throws ReflectiveOperationException {
        for (RegisteredServiceProvider<?> registration : plugin.getServer().getServicesManager().getRegistrations(plugin)) {
            Class<?> service = registration.getService();
            if (SERVICE.equals(service.getName())) {
                Method isTagged = service.getMethod("isTagged", UUID.class);
                Object api = registration.getProvider();
                return (Boolean) isTagged.invoke(api, actor) || (other != null && (Boolean) isTagged.invoke(api, other));
            }
        }
        throw new IllegalStateException("MineageCombat is enabled without its CombatApi service");
    }
}
