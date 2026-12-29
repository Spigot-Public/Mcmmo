package com.gmail.nossr50.runnables.commands;

import java.util.List;

import org.bukkit.command.CommandSender;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.util.scoreboards.LeaderboardPage;
import com.gmail.nossr50.datatypes.database.PlayerStat;
import com.gmail.nossr50.datatypes.skills.SkillType;

public class MctopCommandAsyncTask extends LeaderboardQuery {
    private final SkillType skill;
    private final int page;

    public MctopCommandAsyncTask(int page, SkillType skill, CommandSender sender, boolean useBoard, boolean useChat) {
        super(sender, useBoard, useChat);
        this.page = page;
        this.skill = skill;
    }

    @Override
    protected Runnable readResults() {
        final List<PlayerStat> userStats = MCMMO.getDatabaseManager().readLeaderboard(skill, page, LeaderboardPage.SIZE);

        return new MctopCommandDisplayTask(userStats, page, skill, sender, useBoard, useChat);
    }
}
