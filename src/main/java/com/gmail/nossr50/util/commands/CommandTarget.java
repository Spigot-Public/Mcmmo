package com.gmail.nossr50.util.commands;

import java.util.function.Function;

import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.locale.CommandMessages;
import com.gmail.nossr50.runnables.database.DatabaseConversionTask;
import com.gmail.nossr50.util.player.UserManager;

/** Resolves a command's target on the server thread. Failure sends exactly one denial. */
public final class CommandTarget {
    private final McMMOPlayer online;
    private final PlayerProfile profile;

    private CommandTarget(McMMOPlayer online, PlayerProfile profile) {
        this.online = online;
        this.profile = profile;
    }

    public McMMOPlayer online() { return online; }
    public Player player() { return online == null ? null : online.getPlayer(); }
    public PlayerProfile profile() { return profile; }
    public String name() { return online == null ? profile.getPlayerName() : player().getName(); }

    public static CommandTarget self(CommandSender sender) {
        if (CommandUtils.noConsoleUsage(sender)) return null;
        return tracked(sender, (Player) sender);
    }

    public static McMMOPlayer online(CommandSender sender, String name) {
        Player player = MCMMO.p.getServer().getPlayerExact(name);
        McMMOPlayer user = player == null ? null : UserManager.getPlayerIfLoaded(player);
        return CommandUtils.checkPlayerExistence(sender, name, user) ? user : null;
    }

    /** Read-only queries may use the configured partial-name search. */
    public static CommandTarget resolve(CommandSender sender, String name, boolean offlineAllowed) {
        if (converting(sender)) return null;
        String matched = CommandUtils.getMatchedPlayerName(name);
        Player player = MCMMO.p.getServer().getPlayerExact(matched);
        if (player != null) return tracked(sender, player);
        if (!offlineAllowed) {
            CommandUtils.noPermission(sender);
            return null;
        }
        return offline(sender, matched, loadProfile(matched), MCMMO.p.getServer());
    }

    /** Never expand a prefix for changes. A longer online name can hide an exact offline account. */
    public static CommandTarget forMutation(CommandSender sender, String name) {
        if (converting(sender)) return null;
        return forMutation(sender, name, MCMMO.p.getServer(), CommandTarget::loadProfile);
    }

    static CommandTarget forMutation(CommandSender sender, String name, Server server, Function<String, PlayerProfile> load) {
        Player player = server.getPlayerExact(name);
        if (player == null) return offline(sender, name, load.apply(name), server);
        // A hidden or loading player must never fall back to a second, offline copy.
        if (!name.equalsIgnoreCase(player.getName()) || CommandUtils.hidden(sender, player, false)) {
            CommandMessages.playerNotFound(sender);
            return null;
        }
        return tracked(sender, player);
    }

    private static boolean converting(CommandSender sender) {
        if (!DatabaseConversionTask.inProgress()) return false;
        sender.sendMessage(LocaleLoader.getString("Commands.Database.Processing"));
        return true;
    }

    private static PlayerProfile loadProfile(String name) {
        // Bukkit.getOfflinePlayer(String) can block on a remote lookup.
        return MCMMO.getDatabaseManager().loadPlayerProfile(name, null, false);
    }

    private static CommandTarget offline(CommandSender sender, String name, PlayerProfile profile, Server server) {
        if (!CommandUtils.isLoaded(sender, profile)) return null;
        // Reject fuzzy third-party storage matches and stale names belonging to online players.
        if (!name.equalsIgnoreCase(profile.getPlayerName()) ||
                (profile.getUniqueId() != null && server.getPlayer(profile.getUniqueId()) != null)) {
            CommandMessages.playerNotFound(sender);
            return null;
        }
        return new CommandTarget(null, profile);
    }

    private static CommandTarget tracked(CommandSender sender, Player player) {
        McMMOPlayer user = CommandUtils.loadedPlayer(sender, player);
        return user == null ? null : new CommandTarget(user, user.getProfile());
    }
}
