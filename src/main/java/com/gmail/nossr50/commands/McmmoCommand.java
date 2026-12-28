package com.gmail.nossr50.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.commands.CommandUtils;

public class McmmoCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            // Reserve /mcmmo for the redeem menu without triggering Bukkit's usage message.
            return true;
        }

        boolean help = args[0].equalsIgnoreCase("?") || args[0].equalsIgnoreCase("help")
                || args[0].equalsIgnoreCase("commands");
        if (help && !Permissions.mcmmoHelp(sender)) {
            CommandUtils.noPermission(sender);
            return true;
        }
        if (args.length != 1) {
            return false;
        }
        if (help) {
            sender.sendMessage(LocaleLoader.getString("Commands.mcc.Header"));
            displayGeneralCommands(sender);
            displayOtherCommands(sender);
        }
        return true;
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
}
