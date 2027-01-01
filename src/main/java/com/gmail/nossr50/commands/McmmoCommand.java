package com.gmail.nossr50.commands;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.commands.CommandUtils;

public class McmmoCommand implements CommandExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            if (CommandUtils.noConsoleUsage(sender)) return true;
            if (MCMMO.p.getCredits() == null) sender.sendMessage("§cCredits are currently unavailable");
            else MCMMO.p.getCredits().open(sender);
            return true;
        }

        // Internal action for the link in messages.Redeem. Old links should be silent.
        if (args.length == 2 && args[0].equalsIgnoreCase("cancel")) {
            if (sender instanceof Player && MCMMO.p.getCredits() != null) {
                MCMMO.p.getCredits().cancelRedemption((Player) sender, args[1]);
            }
            return true;
        }

        boolean help = args[0].equalsIgnoreCase("?") || args[0].equalsIgnoreCase("help")
                || args[0].equalsIgnoreCase("commands");
        if (help && !Permissions.mcmmoHelp(sender)) {
            CommandUtils.noPermission(sender);
            return true;
        }
        if (!help || args.length != 1) return false;
        sender.sendMessage(LocaleLoader.getString("Commands.mcc.Header"));
        displayGeneralCommands(sender);
        displayOtherCommands(sender);
        return true;
    }

    private void displayGeneralCommands(CommandSender sender) {
        sender.sendMessage(LocaleLoader.getString("Commands.Help.Stats", LocaleLoader.getString("Commands.Stats")));
        sender.sendMessage(LocaleLoader.getString("Commands.Help.Skill", LocaleLoader.getString("Commands.SkillInfo")));
        sender.sendMessage(LocaleLoader.getString("Commands.Help.Top", LocaleLoader.getString("Commands.Leaderboards")));

        if (Permissions.inspect(sender)) {
            sender.sendMessage(LocaleLoader.getString("Commands.Help.Inspect", LocaleLoader.getString("Commands.Inspect")));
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
