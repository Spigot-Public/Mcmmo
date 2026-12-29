package com.gmail.nossr50.runnables.skills;

import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.ToolType;

public class ToolLowerTask extends BukkitRunnable {
    private final McMMOPlayer skillPlayer;
    private final ToolType tool;

    public ToolLowerTask(McMMOPlayer skillPlayer, ToolType tool) {
        this.skillPlayer = skillPlayer;
        this.tool = tool;
    }

    @Override
    public void run() {
        if (!skillPlayer.getToolPreparationMode(tool)) {
            return;
        }

        skillPlayer.setToolPreparationMode(tool, false);

        if (Config.getInstance().getAbilityMessagesEnabled()) {
            skillPlayer.getPlayer().sendMessage(tool.getLowerTool());
        }
    }
}
