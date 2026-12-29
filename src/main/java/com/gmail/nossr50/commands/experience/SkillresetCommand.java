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
import com.gmail.nossr50.datatypes.skills.XPGainReason;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.EventUtils;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.commands.CommandTarget;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.google.common.collect.ImmutableList;

/**
 * This class mirrors the structure of ExperienceCommand, except the
 * value/quantity argument is removed.
 */
public class SkillresetCommand implements TabExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        int selfArguments = 1;
        boolean others = args.length == selfArguments + 1;
        if (!others && args.length != selfArguments) return false;
        if (!others && CommandUtils.noConsoleUsage(sender)) return true;
        if (!(others ? permissionsCheckOthers(sender) : permissionsCheckSelf(sender))) {
            CommandUtils.noPermission(sender);
            return true;
        }

        String skillName = args[others ? 1 : 0];
        if (!validateArguments(sender, skillName)) return true;
        SkillType skill = skillName.equalsIgnoreCase("all") ? null : SkillType.getSkill(skillName);
        if (CommandUtils.isChildSkill(sender, skill)) return true;
        if (!canReset(sender, skill, others)) {
            CommandUtils.noPermission(sender);
            return true;
        }

        CommandTarget target = others ? CommandTarget.forMutation(sender, args[0]) : CommandTarget.self(sender);
        if (target == null) return true;
        editValues(target.player(), target.profile(), skill);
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
                return StringUtil.copyPartialMatches(args[1], SkillType.SKILL_NAMES, new ArrayList<String>(SkillType.SKILL_NAMES.size()));
            default:
                return ImmutableList.of();
        }
    }

    protected void handleCommand(Player player, PlayerProfile profile, SkillType skill) {
        int levelsRemoved = profile.getSkillLevel(skill);
        float xpRemoved = profile.getSkillXpLevelRaw(skill);

        profile.modifySkill(skill, 0);

        if (player == null) {
            return;
        }

        EventUtils.handleLevelChangeEvent(player, skill, levelsRemoved, xpRemoved, false, XPGainReason.COMMAND);
    }

    protected boolean permissionsCheckSelf(CommandSender sender) {
        return Permissions.skillreset(sender);
    }

    protected boolean permissionsCheckOthers(CommandSender sender) {
        return Permissions.skillresetOthers(sender);
    }

    // Retain existing base grants, but never let "all" skip a skill-specific denial.
    private static boolean canReset(CommandSender sender, SkillType skill, boolean others) {
        if (skill == null) {
            for (SkillType entry : SkillType.NON_CHILD_SKILLS) {
                if (!canReset(sender, entry, others)) {
                    return false;
                }
            }
            return true;
        }
        String prefix = others ? "mcmmo.commands.skillreset.others." : "mcmmo.commands.skillreset.";
        String node = prefix + skill.name().toLowerCase(java.util.Locale.ROOT);
        return !sender.isPermissionSet(node) || sender.hasPermission(node);
    }

    protected void handlePlayerMessageAll(Player player) {
        player.sendMessage(LocaleLoader.getString("Commands.Reset.All"));
    }

    protected void handlePlayerMessageSkill(Player player, SkillType skill) {
        player.sendMessage(LocaleLoader.getString("Commands.Reset.Single", skill.getDisplayName()));
    }

    private boolean validateArguments(CommandSender sender, String skillName) {
        return skillName.equalsIgnoreCase("all") || !CommandUtils.isInvalidSkill(sender, skillName);
    }

    protected static void handleSenderMessage(CommandSender sender, String playerName, SkillType skill) {
        if (skill == null) {
            sender.sendMessage(LocaleLoader.getString("Commands.addlevels.AwardAll.2", playerName));
        }
        else {
            sender.sendMessage(LocaleLoader.getString("Commands.addlevels.AwardSkill.2", skill.getDisplayName(), playerName));
        }
    }

    protected void editValues(Player player, PlayerProfile profile, SkillType skill) {
        if (skill == null) {
            for (SkillType skillType : SkillType.NON_CHILD_SKILLS) {
                handleCommand(player, profile, skillType);
            }

            if (player != null) {
                handlePlayerMessageAll(player);
            }
        }
        else {
            handleCommand(player, profile, skill);

            if (player != null) {
                handlePlayerMessageSkill(player, skill);
            }
        }
    }
}
