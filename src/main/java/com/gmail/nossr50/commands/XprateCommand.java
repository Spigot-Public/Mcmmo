package com.gmail.nossr50.commands;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.util.StringUtil;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.experience.ExperienceConfig;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.StringUtils;
import com.gmail.nossr50.util.commands.CommandUtils;

import com.google.common.collect.ImmutableList;

public class XprateCommand implements TabExecutor {
    private final double ORIGINAL_XP_RATE = ExperienceConfig.getInstance().getExperienceGainsGlobalMultiplier();

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (args.length) {
            case 1:
                if (!args[0].equalsIgnoreCase("reset")) {
                    return false;
                }

                if (!Permissions.xprateReset(sender)) {
                    CommandUtils.noPermission(sender);
                    return true;
                }

                if (MCMMO.p.isXPEventEnabled()) {
                    MCMMO.p.getServer().broadcastMessage(LocaleLoader.getString("Commands.xprate.over"));
                    MCMMO.p.toggleXpEventEnabled();
                }

                ExperienceConfig.getInstance().setExperienceGainsGlobalMultiplier(ORIGINAL_XP_RATE);
                return true;

            case 2:
                if (!Permissions.xprateSet(sender)) {
                    CommandUtils.noPermission(sender);
                    return true;
                }

                if (CommandUtils.isInvalidInteger(sender, args[0])) {
                    return true;
                }

                int newXpRate = Integer.parseInt(args[0]);
                if (newXpRate <= 0) {
                    sender.sendMessage(LocaleLoader.getString("Commands.InvalidInteger"));
                    return true;
                }

                if (CommandUtils.shouldDisableToggle(args[1])) {
                    MCMMO.p.setXPEventEnabled(false);
                }
                else if (CommandUtils.shouldEnableToggle(args[1])) {
                    MCMMO.p.setXPEventEnabled(true);
                }
                else {
                    return false;
                }

                ExperienceConfig.getInstance().setExperienceGainsGlobalMultiplier(newXpRate);

                if (MCMMO.p.isXPEventEnabled()) {
                    MCMMO.p.getServer().broadcastMessage(LocaleLoader.getString("Commands.xprate.started.0"));
                    MCMMO.p.getServer().broadcastMessage(LocaleLoader.getString("Commands.xprate.started.1", newXpRate));
                }
                else {
                    sender.sendMessage(LocaleLoader.getString("Commands.xprate.modified", newXpRate));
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
                if (StringUtils.isInt(args[0])) {
                    return ImmutableList.of();
                }

                return StringUtil.copyPartialMatches(args[0], ImmutableList.of("reset"), new ArrayList<String>(1));
            case 2:
                return StringUtil.copyPartialMatches(args[1], CommandUtils.TRUE_FALSE_OPTIONS, new ArrayList<String>(CommandUtils.TRUE_FALSE_OPTIONS.size()));
            default:
                return ImmutableList.of();
        }
    }
}
