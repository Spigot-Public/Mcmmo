package com.gmail.nossr50.commands.experience;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.commands.CommandTarget;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.google.common.collect.ImmutableList;

public abstract class ExperienceCommand implements TabExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        int selfArguments = 2;
        boolean others = args.length == selfArguments + 1;
        if (!others && args.length != selfArguments) return false;
        if (!others && CommandUtils.noConsoleUsage(sender)) return true;
        if (!(others ? permissionsCheckOthers(sender) : permissionsCheckSelf(sender))) {
            CommandUtils.noPermission(sender);
            return true;
        }

        String skillName = args[others ? 1 : 0];
        String value = args[args.length - 1];
        if (!validateArguments(sender, skillName, value)) return true;
        SkillType skill = skillName.equalsIgnoreCase("all") ? null : SkillType.getSkill(skillName);

        CommandTarget target = others ? CommandTarget.forMutation(sender, args[0]) : CommandTarget.self(sender);
        if (target == null) return true;
        editValues(target.player(), target.profile(), skill, Integer.parseInt(value));
        // Schedule one complete offline snapshot even for an "all" edit.
        if (target.online() == null) target.profile().scheduleAsyncSave();
        if (others) handleSenderMessage(sender, target.name(), skill);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        switch (args.length) {
            case 1:
                List<String> playerNames = CommandUtils.getOnlinePlayerNames(sender);
                return StringUtil.copyPartialMatches(args[0], playerNames, new ArrayList<String>(playerNames.size()));
            case 2:
                return StringUtil.copyPartialMatches(args[1], SkillType.availablePrimaryNames(), new ArrayList<String>());
            default:
                return ImmutableList.of();
        }
    }

    protected abstract boolean permissionsCheckSelf(CommandSender sender);
    protected abstract boolean permissionsCheckOthers(CommandSender sender);
    protected abstract void handleCommand(Player player, PlayerProfile profile, SkillType skill, int value);
    protected abstract void handlePlayerMessageAll(Player player, int value);
    protected abstract void handlePlayerMessageSkill(Player player, int value, SkillType skill);

    private boolean validateArguments(CommandSender sender, String skillName, String value) {
        if (CommandUtils.isInvalidInteger(sender, value)) {
            return false;
        }
        if (skillName.equalsIgnoreCase("all")) {
            return true;
        }
        if (CommandUtils.isInvalidSkill(sender, skillName)) {
            return false;
        }
        SkillType skill = SkillType.getSkill(skillName);
        if (skill == null || !skill.isAvailable()) {
            CommandUtils.noPermission(sender);
            return false;
        }
        return !CommandUtils.isChildSkill(sender, skill);
    }

    protected static void handleSenderMessage(CommandSender sender, String playerName, SkillType skill) {
        if (skill == null) {
            sender.sendMessage(LocaleLoader.getString("Commands.addlevels.AwardAll.2", playerName));
        }
        else {
            sender.sendMessage(LocaleLoader.getString("Commands.addlevels.AwardSkill.2", skill.getDisplayName(), playerName));
        }
    }

    protected void editValues(Player player, PlayerProfile profile, SkillType skill, int value) {
        if (skill == null) {
            for (SkillType skillType : SkillType.NON_CHILD_SKILLS) {
                if (skillType.isAvailable()) {
                    handleCommand(player, profile, skillType, value);
                }
            }

            if (player != null) {
                handlePlayerMessageAll(player, value);
            }
        }
        else {
            handleCommand(player, profile, skill, value);

            if (player != null) {
                handlePlayerMessageSkill(player, value, skill);
            }
        }
    }
}
