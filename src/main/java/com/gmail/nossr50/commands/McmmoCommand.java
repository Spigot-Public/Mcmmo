package com.gmail.nossr50.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.commands.party.PartySubcommandType;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.commands.CommandUtils;

public class McmmoCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean help = args.length > 0 && (args[0].equalsIgnoreCase("?") || args[0].equalsIgnoreCase("help")
                || args[0].equalsIgnoreCase("commands"));
        if (help && !Permissions.mcmmoHelp(sender)) {
            CommandUtils.noPermission(sender);
            return true;
        }
        switch (args.length) {
            case 0:
                sender.sendMessage(LocaleLoader.getLines("mcMMO.Description"));

                if (Config.getInstance().getDonateMessageEnabled()) {
                    sender.sendMessage(LocaleLoader.getString("MOTD.Donate"));
                    sender.sendMessage(LocaleLoader.getString("MOTD.DonateContact"));
                }

                if (Permissions.showversion(sender)) {
                    sender.sendMessage(LocaleLoader.getString("MOTD.Version", mcMMO.p.getDescription().getVersion()));
                }

                mcMMO.getHolidayManager().anniversaryCheck(sender);
                return true;

            case 1:
                if (help) {
                    sender.sendMessage(LocaleLoader.getString("Commands.mcc.Header"));
                    displayGeneralCommands(sender);
                    displayOtherCommands(sender);
                    displayPartyCommands(sender);
                }
                return true;

            default:
                return false;
        }
    }

    private void displayGeneralCommands(CommandSender sender) {
        sender.sendMessage(LocaleLoader.getString("Commands.Help.Stats", LocaleLoader.getString("Commands.Stats")));
        sender.sendMessage(LocaleLoader.getString("Commands.Help.Skill", LocaleLoader.getString("Commands.SkillInfo")));
        sender.sendMessage(LocaleLoader.getString("Commands.Help.Top", LocaleLoader.getString("Commands.Leaderboards")));

        if (Permissions.inspect(sender)) {
            sender.sendMessage(LocaleLoader.getString("Commands.Help.Inspect", LocaleLoader.getString("Commands.Inspect")));
        }

        if (Permissions.mcability(sender)) {
            sender.sendMessage(LocaleLoader.getString("Commands.Help.Ability", LocaleLoader.getString("Commands.ToggleAbility")));
        }
    }

    private void displayOtherCommands(CommandSender sender) {
        sender.sendMessage(LocaleLoader.getString("Commands.Other"));

        if (Permissions.skillreset(sender)) {
            sender.sendMessage(LocaleLoader.getString("Commands.Help.Reset", LocaleLoader.getString("Commands.Reset")));
        }

        if (Permissions.mmoedit(sender)) {
            sender.sendMessage(LocaleLoader.getString("Commands.Help.Edit", LocaleLoader.getString("Commands.mmoedit")));
        }

        if (Permissions.adminChat(sender)) {
            sender.sendMessage(LocaleLoader.getString("Commands.Help.AdminChat", LocaleLoader.getString("Commands.AdminToggle")));
        }

        if (Permissions.mcgod(sender)) {
            sender.sendMessage(LocaleLoader.getString("Commands.Help.God", LocaleLoader.getString("Commands.mcgod")));
        }
    }

    private void displayPartyCommands(CommandSender sender) {
        if (Permissions.party(sender)) {
            sender.sendMessage(LocaleLoader.getString("Commands.Party.Commands"));
            sender.sendMessage(LocaleLoader.getString("Commands.Help.PartyCreate", LocaleLoader.getString("Commands.Party1"), LocaleLoader.getString("Commands.Usage.PartyName")));
            sender.sendMessage(LocaleLoader.getString("Commands.Help.PartyJoin", LocaleLoader.getString("Commands.Party2"), LocaleLoader.getString("Commands.Usage.Player")));
            sender.sendMessage(LocaleLoader.getString("Commands.Help.PartyQuit", LocaleLoader.getString("Commands.Party.Quit")));

            if (Permissions.partySubcommand(sender, PartySubcommandType.CHAT)) {
                sender.sendMessage(LocaleLoader.getString("Commands.Help.PartyChat", LocaleLoader.getString("Commands.Party.Toggle")));
            }

            sender.sendMessage(LocaleLoader.getString("Commands.Help.PartyInvite", LocaleLoader.getString("Commands.Party.Invite"), LocaleLoader.getString("Commands.Usage.Player")));
            sender.sendMessage(LocaleLoader.getString("Commands.Help.PartyAccept", LocaleLoader.getString("Commands.Party.Accept")));

            if (Permissions.partySubcommand(sender, PartySubcommandType.TELEPORT)) {
                sender.sendMessage(LocaleLoader.getString("Commands.Help.PartyTeleport", LocaleLoader.getString("Commands.Party.Teleport"), LocaleLoader.getString("Commands.Usage.Player")));
            }
        }
    }
}
