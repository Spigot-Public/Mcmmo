package com.gmail.nossr50.runnables.skills;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;
import org.bukkit.block.BlockState;
import org.bukkit.block.BrewingStand;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.datatypes.skills.SecondaryAbility;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.events.skills.alchemy.McMMOPlayerBrewEvent;
import com.gmail.nossr50.events.skills.alchemy.McMMOPlayerCatalysisEvent;
import com.gmail.nossr50.skills.alchemy.Alchemy;
import com.gmail.nossr50.skills.alchemy.AlchemyPotionBrewer;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.player.UserManager;

public class AlchemyBrewTask extends BukkitRunnable {
    private static double DEFAULT_BREW_SPEED = 1.0;
    private static int    DEFAULT_BREW_TICKS = 400;

    private BlockState brewingStand;
    private Location location;
    private double brewSpeed;
    private double brewTimer;
    private final Player player;
    private final ItemStack originalIngredient;

    public AlchemyBrewTask(BlockState brewingStand, Player player) {
        this.brewingStand = brewingStand;
        this.location = brewingStand.getLocation();
        this.player = player;
        ItemStack ingredient = ((BrewingStand) brewingStand).getInventory().getIngredient();
        this.originalIngredient = ingredient == null ? null : ingredient.clone();

        brewSpeed = DEFAULT_BREW_SPEED;
        brewTimer = DEFAULT_BREW_TICKS;

        if (UserManager.hasPlayerDataKey(player) && !Misc.isNPCEntity(player) && Permissions.secondaryAbilityEnabled(player, SecondaryAbility.CATALYSIS)) {
            double catalysis = UserManager.getPlayer(player).getAlchemyManager().calculateBrewSpeed(Permissions.lucky(player, SkillType.ALCHEMY));

            McMMOPlayerCatalysisEvent event = new McMMOPlayerCatalysisEvent(player, catalysis);
            mcMMO.p.getServer().getPluginManager().callEvent(event);

            if (!event.isCancelled()) {
                brewSpeed = catalysis;
            }
        }

        if (Alchemy.brewingStandMap.containsKey(location)) {
            Alchemy.brewingStandMap.get(location).cancel();
        }

        Alchemy.brewingStandMap.put(location, this);
        this.runTaskTimer(mcMMO.p, 1, 1);
    }

    boolean matches(BrewingStand stand, ItemStack ingredient) {
        return !AlchemyPotionBrewer.isEmpty(ingredient) && ingredient.isSimilar(originalIngredient)
                && stand.getInventory().equals(((BrewingStand) brewingStand).getInventory());
    }

    private boolean valid() {
        if (player != null && (!player.isValid() || !UserManager.hasPlayerDataKey(player))) {
            return false;
        }
        if (Alchemy.brewingStandMap.get(location) != this || !AlchemyPotionBrewer.isStandPresent(brewingStand)) {
            return false;
        }
        ItemStack current = ((BrewingStand) brewingStand).getInventory().getIngredient();
        return !AlchemyPotionBrewer.isEmpty(current) && current.isSimilar(originalIngredient);
    }

    @Override
    public void run() {
        if (!valid()) {
            cancelBrew();
            return;
        }

        brewTimer -= brewSpeed;
        if (brewTimer < Math.max(brewSpeed, 2)) {
            complete(false);
        }
        else {
            ((BrewingStand) brewingStand).setBrewingTime((int) brewTimer);
        }
    }

    private void complete(boolean forced) {
        cancel();
        if (Alchemy.brewingStandMap.get(location) != this) {
            return;
        }
        try {
            if (!valid()) {
                return;
            }
            if (player != null) {
                McMMOPlayerBrewEvent event = new McMMOPlayerBrewEvent(player, brewingStand);
                mcMMO.p.getServer().getPluginManager().callEvent(event);
                if (event.isCancelled() || !valid()) {
                    return;
                }
            }
            AlchemyPotionBrewer.finishBrewing(brewingStand, player, forced);
        }
        finally {
            releaseStand();
        }
    }

    public void finishImmediately() {
        complete(true);
    }

    public void cancelBrew() {
        cancel();
        releaseStand();
    }

    private void releaseStand() {
        if (Alchemy.brewingStandMap.remove(location, this) && AlchemyPotionBrewer.isSameStand(brewingStand)) {
            ((BrewingStand) brewingStand).setBrewingTime(0);
        }
    }
}
