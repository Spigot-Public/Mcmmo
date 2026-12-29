package com.gmail.nossr50.commands.database;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.util.StringUtil;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.gmail.nossr50.util.commands.CommandTarget;

import com.google.common.collect.ImmutableList;

public class McremoveCommand implements TabExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (args.length) {
            case 1:
                CommandTarget target = CommandTarget.forMutation(sender, args[0]);
                if (target == null) return true;
                String playerName = target.name();
                if (MCMMO.getDatabaseManager().removeUser(playerName)) {
                    sender.sendMessage(LocaleLoader.getString("Commands.mcremove.Success", playerName));
                }
                else {
                    sender.sendMessage(LocaleLoader.getString("Commands.mcremove.Failed", playerName));
                }

                return true;

            default:
                return false;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        switch (args.length) {
            case 1:
                List<String> playerNames = CommandUtils.getOnlinePlayerNames(sender);
                return StringUtil.copyPartialMatches(args[0], playerNames, new ArrayList<String>(playerNames.size()));
            default:
                return ImmutableList.of();
        }
    }
}
