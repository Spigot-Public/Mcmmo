package com.gmail.nossr50.commands.party.teleport;

import java.lang.reflect.Method;
import java.util.logging.Level;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.locale.LocaleLoader;

/** Optional support for the MassiveCore Factions fork that supplies tpaccept.
 * Cache methods only. Claims, membership, permissions and messages can all change. */
final class FactionTeleport {
    private static Plugin factions;
    private static Plugin core;
    private static FactionTeleport hook;
    private static boolean warned;

    private final Method member, faction, none, permitted, board, position, at, language, messages, send;

    private FactionTeleport(Plugin provider, Plugin massive, Class<?> permissions) throws ReflectiveOperationException {
        ClassLoader fac = provider.getClass().getClassLoader();
        ClassLoader mcore = massive.getClass().getClassLoader();
        String base = "com.massivecraft.factions.";
        Class<?> members = fac.loadClass(base + "entity.MPlayer");
        Class<?> boards = fac.loadClass(base + "entity.BoardColl");
        Class<?> ps = mcore.loadClass("com.massivecraft.massivecore.ps.PS");
        Class<?> mixin = mcore.loadClass("com.massivecraft.massivecore.mixin.MixinMessage");
        member = members.getMethod("get", Object.class);
        faction = members.getMethod("getFaction");
        none = faction.getReturnType().getMethod("isNone");
        permitted = permissions.getMethod("canUseOutsideTeleport", members);
        board = boards.getMethod("get");
        position = ps.getMethod("valueOf", Location.class);
        at = boards.getMethod("getFactionAt", ps);
        language = fac.loadClass(base + "lang.Lang").getMethod("get", String.class);
        messages = mixin.getMethod("get");
        send = mixin.getMethod("msgOne", Object.class, String.class);
    }

    static boolean allows(Player host, Player traveler) {
        if (host.isOp()) return true;
        Plugin provider = host.getServer().getPluginManager().getPlugin("Factions");
        if (provider == null) return true;
        Plugin massive = host.getServer().getPluginManager().getPlugin("MassiveCore");
        try {
            if (provider != factions || massive != core) {
                Class<?> permissions;
                try {
                    permissions = provider.getClass().getClassLoader().loadClass("com.massivecraft.factions.entity.MPerm");
                    permissions.getField("ID_TPACCEPT");
                }
                catch (ClassNotFoundException | NoSuchFieldException unsupported) {
                    // Other Factions builds have no tpaccept rule to enforce.
                    permissions = null;
                }
                if (permissions != null && massive == null) throw new IllegalStateException("Missing MassiveCore");
                hook = permissions == null ? null : new FactionTeleport(provider, massive, permissions);
                factions = provider;
                core = massive;
            }
            if (hook == null) return true;
            if (!provider.isEnabled() || !massive.isEnabled()) throw new IllegalStateException("Factions or MassiveCore disabled");
            boolean result = hook.check(host, traveler);
            warned = false;
            return result;
        }
        catch (ReflectiveOperationException | RuntimeException | LinkageError failure) {
            if (!warned) {
                warned = true;
                mcMMO.p.getLogger().log(Level.WARNING, "Cannot verify Factions tpaccept. Blocking party teleports until the check succeeds.", failure);
            }
            host.sendMessage(LocaleLoader.getString("Teleport.Cancelled"));
            return false;
        }
    }

    private boolean check(Player host, Player traveler) throws ReflectiveOperationException {
        Object receiver = member.invoke(null, host);
        Object own = faction.invoke(receiver);
        if ((boolean) none.invoke(own) || own == faction.invoke(member.invoke(null, traveler))) return true;
        Object territory = at.invoke(board.invoke(null), position.invoke(null, host.getLocation()));
        if (territory == null) throw new IllegalStateException("Missing Factions territory");
        if (territory != own || (boolean) permitted.invoke(null, receiver)) return true;

        // Use the same language key and formatting pipeline as Essentials requests.
        send.invoke(messages.invoke(null), host, language.invoke(null, "gameplay.teleport-requests.denied"));
        return false;
    }
}
