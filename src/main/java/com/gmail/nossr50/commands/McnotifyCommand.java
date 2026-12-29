package com.gmail.nossr50.commands;

import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.commands.CommandTarget;

import com.google.common.collect.ImmutableList;

public class McnotifyCommand implements TabExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (args.length) {
            case 0:
                CommandTarget self = CommandTarget.self(sender);
                if (self == null) return true;
                McMMOPlayer skillPlayer = self.online();

                sender.sendMessage(LocaleLoader.getString("Commands.Notifications." + (skillPlayer.useChatNotifications() ? "Off" : "On")));
                skillPlayer.toggleChatNotifications();
                return true;

            default:
                return false;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return ImmutableList.of();
    }
}
