package com.gmail.nossr50.runnables.skills;

import org.bukkit.Location;
import org.bukkit.block.BrewingStand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.skills.alchemy.Alchemy;
import com.gmail.nossr50.skills.alchemy.AlchemyPotionBrewer;

public class AlchemyBrewCheckTask extends BukkitRunnable {
    private final Player player;
    private final BrewingStand brewingStand;

    public AlchemyBrewCheckTask(Player player, BrewingStand brewingStand) {
        this.player = player;
        this.brewingStand = brewingStand;
    }

    @Override
    public void run() {
        if (!AlchemyPotionBrewer.isSameStand(brewingStand) || (player != null && !player.isValid())) {
            return;
        }
        Location location = brewingStand.getLocation();
        ItemStack[] contents = brewingStand.getInventory().getContents();
        boolean validBrew = AlchemyPotionBrewer.isValidBrew(player, contents);
        AlchemyBrewTask previous = Alchemy.brewingStandMap.get(location);
        if (previous != null) {
            if (validBrew && previous.matches(brewingStand, contents[Alchemy.INGREDIENT_SLOT])) {
                return;
            }
            previous.cancelBrew();
        }
        if (validBrew) {
            new AlchemyBrewTask(brewingStand, player);
        }
    }
}
