package com.gmail.nossr50.runnables.commands;

import java.util.Map;

import org.bukkit.command.CommandSender;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.datatypes.skills.SkillType;

public class McrankCommandAsyncTask extends LeaderboardQuery {
    private final String playerName;

    public McrankCommandAsyncTask(String playerName, CommandSender sender, boolean useBoard, boolean useChat) {
        super(sender, useBoard, useChat);
        this.playerName = playerName;
    }

    @Override
    protected Runnable readResults() {
        Map<SkillType, Integer> skills = MCMMO.getDatabaseManager().readRank(playerName);

        return new McrankCommandDisplayTask(skills, sender, playerName, useBoard, useChat);
    }
}
