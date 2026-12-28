package com.gmail.nossr50.commands.party;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import com.gmail.nossr50.locale.LocaleLoader;

public class PartyHelpCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (args.length) {
            case 1:
                sender.sendMessage(LocaleLoader.getString("Party.Help.3", LocaleLoader.getString("Party.HelpCommand.Join"), LocaleLoader.getString("Party.HelpCommand.Quit")));
                sender.sendMessage(LocaleLoader.getString("Party.Help.1", LocaleLoader.getString("Party.HelpCommand.Create")));
                sender.sendMessage(LocaleLoader.getString("Party.Help.4", LocaleLoader.getString("Party.HelpCommand.Lock")));
                sender.sendMessage(LocaleLoader.getString("Party.Help.5", LocaleLoader.getString("Party.HelpCommand.Password")));
                sender.sendMessage(LocaleLoader.getString("Party.Help.6", LocaleLoader.getString("Party.HelpCommand.Kick")));
                sender.sendMessage(LocaleLoader.getString("Party.Help.7", LocaleLoader.getString("Party.HelpCommand.Leader")));
                sender.sendMessage(LocaleLoader.getString("Party.Help.8", LocaleLoader.getString("Party.HelpCommand.Disband")));
                sender.sendMessage(LocaleLoader.getString("Party.Help.9", LocaleLoader.getString("Party.HelpCommand.ItemShare")));
                sender.sendMessage(LocaleLoader.getString("Party.Help.10", LocaleLoader.getString("Party.HelpCommand.XpShare")));
                return true;

            default:
                sender.sendMessage(LocaleLoader.getString("Commands.Usage.1", "party", "help"));
                return true;
        }
    }
}
