package com.gmail.nossr50.commands;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.util.StringUtil;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.gmail.nossr50.util.commands.CommandTarget;

import com.google.common.collect.ImmutableList;

public abstract class ToggleCommand implements TabExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (args.length) {
            case 0:
                if (CommandUtils.noConsoleUsage(sender)) {
                    return true;
                }

                if (!hasSelfPermission(sender)) {
                    CommandUtils.noPermission(sender);
                    return true;
                }

                CommandTarget self = CommandTarget.self(sender);
                if (self != null) applyCommandAction(self.online());
                return true;

            case 1:
                if (!hasOtherPermission(sender)) {
                    CommandUtils.noPermission(sender);
                    return true;
                }

                McMMOPlayer target = CommandTarget.online(sender, args[0]);
                if (target == null) return true;
                applyCommandAction(target);
                sendSuccessMessage(sender, target.getPlayer().getName());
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

    protected abstract boolean hasOtherPermission(CommandSender sender);
    protected abstract boolean hasSelfPermission(CommandSender sender);
    protected abstract void applyCommandAction(McMMOPlayer skillPlayer);
    protected abstract void sendSuccessMessage(CommandSender sender, String playerName);
}
