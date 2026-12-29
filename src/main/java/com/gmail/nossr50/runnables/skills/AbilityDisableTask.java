package com.gmail.nossr50.runnables.skills;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.AbilityType;
import com.gmail.nossr50.util.EventUtils;
import com.gmail.nossr50.util.skills.ParticleEffectUtils;
import com.gmail.nossr50.util.skills.SkillUtils;

public class AbilityDisableTask extends BukkitRunnable {
    private final McMMOPlayer skillPlayer;
    private final AbilityType ability;

    public AbilityDisableTask(McMMOPlayer skillPlayer, AbilityType ability) {
        this.skillPlayer = skillPlayer;
        this.ability = ability;
    }

    @Override
    public void run() {
        if (!skillPlayer.getAbilityMode(ability)) {
            return;
        }

        Player player = skillPlayer.getPlayer();

        switch (ability) {
            case SUPER_BREAKER:
            case GIGA_DRILL_BREAKER:
                SkillUtils.handleAbilitySpeedDecrease(player);
                // Fallthrough

            case BERSERK:
                if (Config.getInstance().getRefreshChunksEnabled()) {
                    resendChunkRadiusAt(player, 1);
                }
                // Fallthrough

            default:
                break;
        }

        EventUtils.callAbilityDeactivateEvent(player, ability);

        skillPlayer.setAbilityMode(ability, false);

        ParticleEffectUtils.playAbilityDisabledEffect(player);

        if (skillPlayer.useChatNotifications()) {
            player.sendMessage(ability.getAbilityOff());
        }

        SkillUtils.sendSkillMessage(player, ability.getAbilityPlayerOff(player));
        skillPlayer.scheduleCooldown(ability);
    }

    private void resendChunkRadiusAt(Player player, int radius) {
        Location location = player.getLocation();
        World world = player.getWorld();

        int chunkX = location.getBlockX() >> 4;
        int chunkZ = location.getBlockZ() >> 4;

        for (int x = chunkX - radius; x < chunkX + radius; x++) {
            for (int z = chunkZ - radius; z < chunkZ + radius; z++) {
                if (world.isChunkLoaded(x, z)) world.refreshChunk(x, z);
            }
        }
    }
}
