package com.gmail.nossr50.commands.player;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;
import org.bukkit.util.StringUtil;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.runnables.commands.MctopCommandAsyncTask;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.StringUtils;
import com.gmail.nossr50.util.scoreboards.LeaderboardPage;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.google.common.collect.ImmutableList;

public class MctopCommand implements TabExecutor {
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        SkillType skill = null;

        switch (args.length) {
            case 0:
                display(1, skill, sender);
                return true;

            case 1:
                if (StringUtils.isInt(args[0])) {
                    display(Integer.parseInt(args[0]), skill, sender);
                    return true;
                }

                skill = extractSkill(sender, args[0]);

                if (skill == null) {
                    return true;
                }

                display(1, skill, sender);
                return true;

            case 2:
                skill = extractSkill(sender, args[0]);

                if (skill == null || CommandUtils.isInvalidInteger(sender, args[1])) {
                    return true;
                }

                display(Integer.parseInt(args[1]), skill, sender);
                return true;

            default:
                return false;
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        switch (args.length) {
            case 1:
                return StringUtil.copyPartialMatches(args[0], SkillType.availablePrimaryNames(), new ArrayList<String>());
            default:
                return ImmutableList.of();
        }
    }

    static boolean validPage(int page) {
        return page > 0 && page <= Integer.MAX_VALUE / LeaderboardPage.SIZE;
    }

    private void display(int page, SkillType skill, CommandSender sender) {
        if (!validPage(page)) {
            sender.sendMessage(LocaleLoader.getString("Guides.Page.Invalid"));
            return;
        }
        boolean useBoard = (sender instanceof Player) && (Config.getInstance().getTopUseBoard());
        boolean useChat = !useBoard || Config.getInstance().getTopUseChat();

        new MctopCommandAsyncTask(page, skill, sender, useBoard, useChat).submit();
    }

    private SkillType extractSkill(CommandSender sender, String skillName) {
        if (CommandUtils.isInvalidSkill(sender, skillName)) {
            return null;
        }

        SkillType skill = SkillType.getSkill(skillName);

        if (!Permissions.mctop(sender, skill)) {
            CommandUtils.noPermission(sender);
            return null;
        }

        if (CommandUtils.isChildSkill(sender, skill)) {
            return null;
        }

        return skill;
    }
}
