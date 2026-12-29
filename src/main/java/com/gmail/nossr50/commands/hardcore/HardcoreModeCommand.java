package com.gmail.nossr50.commands.hardcore;

import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.util.StringUtil;

import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.util.StringUtils;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.gmail.nossr50.locale.LocaleLoader;

import com.google.common.collect.ImmutableList;

public abstract class HardcoreModeCommand implements TabExecutor {
    protected final DecimalFormat percent = new DecimalFormat("##0.00%");

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (args.length) {
            case 0:
                if (!checkTogglePermissions(sender)) {
                    CommandUtils.noPermission(sender);
                    return true;
                }

                if (checkEnabled(null)) {
                    disable(null);
                }
                else {
                    enable(null);
                }

                return true;

            case 1:
                if (CommandUtils.shouldEnableToggle(args[0])) {
                    if (!checkTogglePermissions(sender)) {
                        CommandUtils.noPermission(sender);
                        return true;
                    }

                    enable(null);
                    return true;
                }

                if (CommandUtils.shouldDisableToggle(args[0])) {
                    if (!checkTogglePermissions(sender)) {
                        CommandUtils.noPermission(sender);
                        return true;
                    }

                    disable(null);
                    return true;
                }

                if (!checkModifyPermissions(sender)) {
                    CommandUtils.noPermission(sender);
                    return true;
                }

                if (CommandUtils.isInvalidDouble(sender, args[0])) {
                    return true;
                }

                double amount = Double.parseDouble(args[0]);
                // Match the bounds enforced by Config on startup.
                if (amount < 0.01D || amount > 100.0D) {
                    sender.sendMessage(LocaleLoader.getString("Commands.InvalidPercentage"));
                    return true;
                }
                modify(sender, amount);
                return true;

            case 2:
                if (!checkTogglePermissions(sender)) {
                    CommandUtils.noPermission(sender);
                    return true;
                }

                if (CommandUtils.isInvalidSkill(sender, args[0])) {
                    return true;
                }

                SkillType skill = SkillType.getSkill(args[0]);

                if (CommandUtils.isChildSkill(sender, skill)) {
                    return true;
                }

                if (CommandUtils.shouldEnableToggle(args[1])) {
                    enable(skill);
                    return true;
                }

                if (CommandUtils.shouldDisableToggle(args[1])) {
                    disable(skill);
                    return true;
                }

                return false;

            default:
                return false;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        switch (args.length) {
            case 1:
                if (StringUtils.isDouble(args[0])) {
                    return ImmutableList.of();
                }

                return StringUtil.copyPartialMatches(args[0], CommandUtils.TRUE_FALSE_OPTIONS, new ArrayList<String>(CommandUtils.TRUE_FALSE_OPTIONS.size()));
            default:
                return ImmutableList.of();
        }
    }

    protected abstract boolean checkTogglePermissions(CommandSender sender);
    protected abstract boolean checkModifyPermissions(CommandSender sender);
    protected abstract boolean checkEnabled(SkillType skill);
    protected abstract void enable(SkillType skill);
    protected abstract void disable(SkillType skill);
    protected abstract void modify(CommandSender sender, double newPercentage);
}
