package com.gmail.nossr50.runnables.items;

import org.bukkit.World;
import org.bukkit.entity.Player;

import com.gmail.nossr50.commands.party.teleport.PtpCommand;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.EventUtils;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.SkillUtils;

public class TeleportationWarmup extends TeleportWarmup {
    private final McMMOPlayer destination;
    private final int destinationGeneration;
    private final World destinationWorld;
    private final boolean automatic;

    public TeleportationWarmup(McMMOPlayer requester, McMMOPlayer destination) {
        this(requester, destination, !destination.getPartyTeleportRecord().isConfirmRequired());
    }

    public TeleportationWarmup(McMMOPlayer requester, McMMOPlayer destination, boolean automatic) {
        super(requester);
        this.destination = destination;
        this.destinationGeneration = destination.getTeleportGeneration();
        this.destinationWorld = destination.getPlayer().getWorld();
        this.automatic = automatic;
    }

    @Override
    protected void complete(Player player) {
        if (allowed(player)) {
            EventUtils.handlePartyTeleportEvent(player, destination.getPlayer(), () -> allowed(player));
        }
    }

    // Check again after the cancellable party event. A listener can change a
    // claim, teleport the host, revoke permission or start combat synchronously.
    private boolean allowed(Player player) {
        Player target = destination.getPlayer();
        if (!stillHere() || destination.getTeleportGeneration() != destinationGeneration
                || target.getWorld() != destinationWorld || !UserManager.hasPlayerDataKey(target)
                || UserManager.getPlayer(target) != destination) {
            player.sendMessage(LocaleLoader.getString("Teleport.Cancelled"));
            return false;
        }
        if (!PtpCommand.checkParticipants(player, player, target)) return false;

        int cooldown = Config.getInstance().getPTPCommandRecentlyHurtCooldown();
        if (cooldown > 0) {
            long lastInjury = requester.getRecentlyHurt();
            int remaining = SkillUtils.calculateTimeLeft(lastInjury * Misc.TIME_CONVERSION_FACTOR, cooldown, player);
            if (remaining > 0) {
                player.sendMessage(LocaleLoader.getString("Item.Injured.Wait", remaining));
                return false;
            }
        }
        return PtpCommand.canReceive(player, target, automatic);
    }
}
