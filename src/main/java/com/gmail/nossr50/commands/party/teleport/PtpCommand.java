package com.gmail.nossr50.commands.party.teleport;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.party.Party;
import com.gmail.nossr50.datatypes.party.PartyFeature;
import com.gmail.nossr50.datatypes.party.PartyTeleportRecord;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.party.PartyManager;
import com.gmail.nossr50.runnables.items.TeleportationWarmup;
import com.gmail.nossr50.util.CombatAccess;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.SkillUtils;

import com.google.common.collect.ImmutableList;

public class PtpCommand implements TabExecutor {
    public static final List<String> TELEPORT_SUBCOMMANDS = ImmutableList.of("toggle", "accept", "acceptany", "acceptall");

    private CommandExecutor ptpToggleCommand = new PtpToggleCommand();
    private CommandExecutor ptpAcceptAnyCommand = new PtpAcceptAnyCommand();
    private CommandExecutor ptpAcceptCommand = new PtpAcceptCommand();

    private enum Action {
        TOGGLE(Permissions::partyTeleportToggle),
        ACCEPT_ANY(Permissions::partyTeleportAcceptAll),
        ACCEPT(Permissions::partyTeleportAccept),
        SEND(Permissions::partyTeleportSend);

        private final Predicate<CommandSender> permission;

        Action(Predicate<CommandSender> permission) {
            this.permission = permission;
        }

        static Action fromArgument(String argument) {
            if (argument.equalsIgnoreCase("toggle")) {
                return TOGGLE;
            }
            if (argument.equalsIgnoreCase("acceptany") || argument.equalsIgnoreCase("acceptall")) {
                return ACCEPT_ANY;
            }
            if (argument.equalsIgnoreCase("accept")) {
                return ACCEPT;
            }
            return SEND;
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (CommandUtils.noConsoleUsage(sender)) {
            return true;
        }

        Action action = args.length == 0 ? null : Action.fromArgument(args[0]);
        if (action != null && !action.permission.test(sender)) {
            CommandUtils.noPermission(sender);
            return true;
        }

        Player player = (Player) sender;

        if (!UserManager.hasPlayerDataKey(player)) {
            return true;
        }

        McMMOPlayer mcMMOPlayer = UserManager.getPlayer(player);

        if (!mcMMOPlayer.inParty()) {
            sender.sendMessage(LocaleLoader.getString("Commands.Party.None"));
            return true;
        }

        Party party = mcMMOPlayer.getParty();

        if (party.getLevel() < Config.getInstance().getPartyFeatureUnlockLevel(PartyFeature.TELEPORT)) {
            sender.sendMessage(LocaleLoader.getString("Party.Feature.Disabled.2"));
            return true;
        }

        switch (args.length) {
            case 1:
                if (action == Action.TOGGLE) {
                    return ptpToggleCommand.onCommand(sender, command, label, args);
                }

                if (action == Action.ACCEPT_ANY) {
                    return ptpAcceptAnyCommand.onCommand(sender, command, label, args);
                }

                long recentlyHurt = mcMMOPlayer.getRecentlyHurt();
                int hurtCooldown = Config.getInstance().getPTPCommandRecentlyHurtCooldown();

                if (hurtCooldown > 0) {
                    int timeRemaining = SkillUtils.calculateTimeLeft(recentlyHurt * Misc.TIME_CONVERSION_FACTOR, hurtCooldown, player);

                    if (timeRemaining > 0) {
                        player.sendMessage(LocaleLoader.getString("Item.Injured.Wait", timeRemaining));
                        return true;
                    }
                }

                if (action == Action.ACCEPT) {
                    return ptpAcceptCommand.onCommand(sender, command, label, args);
                }

                sendTeleportRequest(sender, player, CommandUtils.getMatchedPlayerName(args[0]));
                return true;

            default:
                return false;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return args.length == 1 ? completeArgument(sender, args[0]) : ImmutableList.of();
    }

    public static List<String> completeArgument(CommandSender sender, String argument) {
        if (!(sender instanceof Player) || !Permissions.partyTeleport(sender)) return ImmutableList.of();
        Player player = (Player) sender;
        if (!UserManager.hasPlayerDataKey(player)) return ImmutableList.of();
        Party party = UserManager.getPlayer(player).getParty();
        if (party == null) return ImmutableList.of();
        List<String> matches = StringUtil.copyPartialMatches(argument, TELEPORT_SUBCOMMANDS, new ArrayList<String>());
        if (matches.isEmpty() && Permissions.partyTeleportSend(sender)) {
            StringUtil.copyPartialMatches(argument, party.getOnlinePlayerNames(player), matches);
        }
        return matches;
    }

    public static boolean hasPermission(CommandSender sender, String argument) {
        return Action.fromArgument(argument).permission.test(sender);
    }

    private void sendTeleportRequest(CommandSender sender, Player player, String targetName) {
        if (!canTeleport(sender, player, targetName)) {
            return;
        }

        McMMOPlayer mcMMOTarget = UserManager.getPlayer(targetName);
        Player target = mcMMOTarget.getPlayer();

        PartyTeleportRecord ptpRecord = mcMMOTarget.getPartyTeleportRecord();

        if (!ptpRecord.isConfirmRequired()) {
            handleTeleportWarmup(player, target, true);
            return;
        }

        ptpRecord.setRequestor(player);
        ptpRecord.actualizeTimeout();

        player.sendMessage(LocaleLoader.getString("Commands.Invite.Success"));

        target.sendMessage(LocaleLoader.getString("Commands.ptp.Request1", player.getName()));
        target.sendMessage(LocaleLoader.getString("Commands.ptp.Request2", Config.getInstance().getPTPCommandTimeout()));
    }

    protected static boolean checkWorldPermissions(Player requester, Player destination) {
        if (!Config.getInstance().getPTPCommandWorldPermissions() || Permissions.partyTeleportAllWorlds(requester)) {
            return true;
        }

        World from = requester.getWorld();
        World to = destination.getWorld();

        if (!Permissions.partyTeleportWorld(requester, from) || (from != to && !Permissions.partyTeleportWorld(requester, to))) {
            CommandUtils.noPermission(requester);
            return false;
        }

        return true;
    }

    protected static boolean canTeleport(CommandSender sender, Player player, String targetName) {
        Player target = player.getServer().getPlayerExact(targetName);
        McMMOPlayer mcMMOTarget = UserManager.hasPlayerDataKey(target) ? UserManager.getPlayer(target) : null;

        if (!CommandUtils.checkPlayerExistence(sender, targetName, mcMMOTarget)) {
            return false;
        }
        return checkParticipants(player, player, target);
    }

    /** The player accepting a request is the destination, not the traveler. */
    public static boolean checkParticipants(Player actor, Player player, Player target) {
        if (!player.isOnline() || !target.isOnline() || !UserManager.hasPlayerDataKey(player)
                || !UserManager.hasPlayerDataKey(target) || !player.canSee(target) || !target.canSee(player)) {
            actor.sendMessage(LocaleLoader.getString("Commands.Offline"));
            return false;
        }

        if (player.equals(target)) {
            actor.sendMessage(LocaleLoader.getString("Party.Teleport.Self"));
            return false;
        }

        if (!PartyManager.inSameParty(player, target)) {
            actor.sendMessage(LocaleLoader.getString("Party.NotInYourParty", actor == player ? target.getName() : player.getName()));
            return false;
        }

        if (!UserManager.getPlayer(target).getPartyTeleportRecord().isEnabled()) {
            actor.sendMessage(LocaleLoader.getString("Party.Teleport.Disabled", target.getName()));
            return false;
        }

        if (!player.isValid() || !target.isValid() || player.isDead() || target.isDead()) {
            actor.sendMessage(LocaleLoader.getString("Party.Teleport.Dead"));
            return false;
        }

        if (!Permissions.partyTeleportSend(player)) {
            CommandUtils.noPermission(actor);
            return false;
        }
        if (CombatAccess.blocked(actor, actor == player ? target : player)) {
            return false;
        }

        int cooldown = Config.getInstance().getPTPCommandCooldown();
        if (cooldown > 0) {
            long lastUse = UserManager.getPlayer(player).getPartyTeleportRecord().getLastUse();
            int remaining = SkillUtils.calculateTimeLeft(lastUse * Misc.TIME_CONVERSION_FACTOR, cooldown, player);
            if (remaining > 0) {
                actor.sendMessage(LocaleLoader.getString("Item.Generic.Wait", remaining));
                return false;
            }
        }
        return checkWorldPermissions(player, target);
    }

    public static boolean canReceive(Player traveler, Player host, boolean automatic) {
        PartyTeleportRecord record = UserManager.getPlayer(host).getPartyTeleportRecord();
        if (!Permissions.partyTeleportAccept(host)
                || (automatic && (!Permissions.partyTeleportAcceptAll(host) || record.isConfirmRequired()))) {
            traveler.sendMessage(LocaleLoader.getString("Party.Teleport.Disabled", host.getName()));
            return false;
        }
        return FactionTeleport.allows(host, traveler);
    }

    protected static void handleTeleportWarmup(Player teleportingPlayer, Player targetPlayer, boolean automatic) {
        if (!canReceive(teleportingPlayer, targetPlayer, automatic)) return;
        McMMOPlayer mcMMOPlayer = UserManager.getPlayer(teleportingPlayer);
        McMMOPlayer mcMMOTarget = UserManager.getPlayer(targetPlayer);

        if (mcMMOPlayer.getTeleportCommenceLocation() != null) {
            teleportingPlayer.sendMessage(LocaleLoader.getString("Teleport.Cancelled"));
            return;
        }

        long warmup = Config.getInstance().getPTPCommandWarmup();
        mcMMOPlayer.actualizeTeleportCommenceLocation(teleportingPlayer);
        new TeleportationWarmup(mcMMOPlayer, mcMMOTarget, automatic).begin(warmup);
    }
}
