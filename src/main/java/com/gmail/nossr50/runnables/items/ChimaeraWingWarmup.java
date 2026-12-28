package com.gmail.nossr50.runnables.items;

import org.bukkit.entity.Player;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.ChimaeraWing;
import com.gmail.nossr50.util.CombatAccess;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.skills.SkillUtils;

public class ChimaeraWingWarmup extends TeleportWarmup {
    private final int slot;

    public ChimaeraWingWarmup(McMMOPlayer requester) {
        super(requester);
        this.slot = requester.getPlayer().getInventory().getHeldItemSlot();
    }

    @Override
    protected void complete(Player player) {
        if (!Config.getInstance().getChimaeraEnabled()) return;
        if (!Permissions.chimaeraWing(player)) {
            player.sendMessage(LocaleLoader.getString("mcMMO.NoPermission"));
            return;
        }
        if (CombatAccess.blocked(player, null)) {
            return;
        }
        long recentlyHurt = requester.getRecentlyHurt();
        int hurtCooldown = Config.getInstance().getChimaeraRecentlyHurtCooldown();

        if (hurtCooldown > 0) {
            int timeRemaining = SkillUtils.calculateTimeLeft(recentlyHurt * Misc.TIME_CONVERSION_FACTOR, hurtCooldown, player);

            if (timeRemaining > 0) {
                player.sendMessage(LocaleLoader.getString("Item.Injured.Wait", timeRemaining));
                return;
            }
        }

        ChimaeraWing.chimaeraExecuteTeleport(requester, origin, slot);
    }
}
