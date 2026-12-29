package com.gmail.nossr50.runnables.skills;

import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.AbilityType;

public class AbilityCooldownTask extends BukkitRunnable {
    private final McMMOPlayer skillPlayer;
    private final AbilityType ability;

    public AbilityCooldownTask(McMMOPlayer skillPlayer, AbilityType ability) {
        this.skillPlayer = skillPlayer;
        this.ability = ability;
    }

    @Override
    public void run() {
        if (!skillPlayer.getPlayer().isOnline() || skillPlayer.getAbilityMode(ability) || skillPlayer.getAbilityInformed(ability)) {
            return;
        }

        skillPlayer.setAbilityInformed(ability, true);
        if (skillPlayer.useChatNotifications()) {
            skillPlayer.getPlayer().sendMessage(ability.getAbilityRefresh());
        }
    }
}
