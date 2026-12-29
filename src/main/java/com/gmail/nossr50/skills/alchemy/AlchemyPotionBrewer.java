package com.gmail.nossr50.skills.alchemy;

import java.util.Arrays;
import java.util.List;

import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.block.BrewingStand;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.BrewerInventory;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.skills.alchemy.PotionConfig;
import com.gmail.nossr50.datatypes.skills.SecondaryAbility;
import com.gmail.nossr50.datatypes.skills.alchemy.AlchemyPotion;
import com.gmail.nossr50.datatypes.skills.alchemy.PotionStage;
import com.gmail.nossr50.events.fake.FakeBrewEvent;
import com.gmail.nossr50.runnables.player.PlayerUpdateInventoryTask;
import com.gmail.nossr50.runnables.skills.AlchemyBrewCheckTask;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.player.UserManager;

public final class AlchemyPotionBrewer {
    public static boolean isValidBrew(Player player, ItemStack[] contents) {
        if (!isValidIngredient(player, contents[Alchemy.INGREDIENT_SLOT])) {
            return false;
        }

        for (int i = 0; i < 3; i++) {
            if (contents[i] == null || contents[i].getType() != Material.POTION) {
                continue;
            }

            if (getChildPotion(PotionConfig.getInstance().getPotion(contents[i].getDurability()), contents[Alchemy.INGREDIENT_SLOT]) != null) {
                return true;
            }
        }

        return false;
    }

    private static AlchemyPotion getChildPotion(AlchemyPotion potion, ItemStack ingredient) {
        if (potion != null && potion.getChildDataValue(ingredient) != -1) {
            return PotionConfig.getInstance().getPotion(potion.getChildDataValue(ingredient));
        }

        return null;
    }

    public static boolean isEmpty(ItemStack item) {
        return item == null || item.getType() == Material.AIR || item.getAmount() <= 0;
    }

    public static boolean isValidIngredient(Player player, ItemStack item) {
        if (isEmpty(item) || (player != null && !UserManager.hasPlayerDataKey(player))) {
            return false;
        }

        for (ItemStack ingredient : getValidIngredients(player)) {
            if (item.isSimilar(ingredient)) {
                return true;
            }
        }

        return false;
    }

    private static List<ItemStack> getValidIngredients(Player player) {
        return PotionConfig.getInstance().getIngredients((player == null || !Permissions.secondaryAbilityEnabled(player, SecondaryAbility.CONCOCTIONS)) ? 1 : UserManager.getPlayer(player).getAlchemyManager().getTier());
    }

    public static void finishBrewing(BlockState brewingStand, Player player, boolean forced) {
        if (!isSameStand(brewingStand)) {
            return;
        }

        BrewerInventory inventory = ((BrewingStand) brewingStand).getInventory();
        ItemStack[] before = inventory.getContents();
        for (int slot = 0; slot < before.length; slot++) {
            if (before[slot] != null) {
                before[slot] = before[slot].clone();
            }
        }
        ItemStack ingredient = before[Alchemy.INGREDIENT_SLOT];
        if (!isValidIngredient(player, ingredient)) {
            return;
        }

        PotionConfig recipes = PotionConfig.getInstance();
        ItemStack[] after = before.clone();
        PotionStage[] stages = new PotionStage[3];
        boolean changed = false;
        for (int i = 0; i < stages.length; i++) {
            ItemStack item = before[i];
            if (isEmpty(item) || !recipes.isValidPotion(item)) {
                continue;
            }
            AlchemyPotion input = recipes.getPotion(item.getDurability());
            AlchemyPotion output = getChildPotion(input, ingredient);
            if (output != null && output != input) {
                after[i] = output.toItemStack(item.getAmount());
                stages[i] = PotionStage.getPotionStage(input, output);
                changed = true;
            }
        }
        if (!changed) {
            return;
        }

        // Fire the normal Bukkit event with the original contents. A cancelled
        // or changed inventory must never leave a free potion or consume items.
        FakeBrewEvent event = new FakeBrewEvent(brewingStand.getBlock(), inventory);
        MCMMO.p.getServer().getPluginManager().callEvent(event);
        if (event.isCancelled() || !isSameStand(brewingStand)
                || !Arrays.equals(before, inventory.getContents())
                || !isValidIngredient(player, ingredient)) {
            return;
        }

        ItemStack remainder = null;
        if (ingredient.getAmount() > 1) {
            remainder = ingredient.clone();
            remainder.setAmount(ingredient.getAmount() - 1);
        }
        after[Alchemy.INGREDIENT_SLOT] = remainder;
        inventory.setContents(after);

        if (!forced) {
            scheduleUpdate(inventory);
        }
        if (player != null && UserManager.hasPlayerDataKey(player)) {
            AlchemyManager manager = UserManager.getPlayer(player).getAlchemyManager();
            for (PotionStage stage : stages) {
                if (stage != null) {
                    manager.handlePotionBrewSuccesses(stage, 1);
                }
            }
        }
    }

    public static boolean isStandPresent(BlockState stand) {
        return stand.getWorld().isChunkLoaded(stand.getX() >> 4, stand.getZ() >> 4)
                && stand.getBlock().getType() == Material.BREWING_STAND;
    }

    // A stand can be replaced at the same coordinates during a plugin event.
    // Compare its backing inventory at transaction boundaries, not every tick.
    public static boolean isSameStand(BlockState stand) {
        if (!(stand instanceof BrewingStand) || !isStandPresent(stand)) {
            return false;
        }
        BlockState current = stand.getBlock().getState();
        return current instanceof BrewingStand
                && ((BrewingStand) current).getInventory().equals(((BrewingStand) stand).getInventory());
    }

    public static boolean transferItems(InventoryView view, int fromSlot, ClickType click) {
        if (fromSlot < view.getTopInventory().getSize() || fromSlot >= view.countSlots()
                || (!click.isLeftClick() && !click.isRightClick())) {
            return false;
        }
        ItemStack from = view.getItem(fromSlot);
        ItemStack to = view.getItem(Alchemy.INGREDIENT_SLOT);
        if (isEmpty(from) || (!isEmpty(to) && !to.isSimilar(from))) {
            return false;
        }

        int amount = isEmpty(to) ? 0 : to.getAmount();
        int limit = Math.min(view.getTopInventory().getMaxStackSize(), from.getMaxStackSize());
        int moved = Math.min(limit - amount, click.isRightClick() ? 1 : from.getAmount());
        if (moved <= 0) {
            return false;
        }

        ItemStack target = from.clone();
        target.setAmount(amount + moved);
        ItemStack remainder = from.clone();
        remainder.setAmount(from.getAmount() - moved);
        view.setItem(Alchemy.INGREDIENT_SLOT, target);
        view.setItem(fromSlot, remainder.getAmount() == 0 ? null : remainder);
        return true;
    }

    public static void scheduleCheck(Player player, BrewingStand brewingStand) {
        new AlchemyBrewCheckTask(player, brewingStand).runTask(MCMMO.p);
    }

    public static void scheduleUpdate(Inventory inventory) {
        for (HumanEntity humanEntity : inventory.getViewers()) {
            if (humanEntity instanceof Player) {
                new PlayerUpdateInventoryTask((Player) humanEntity).runTask(MCMMO.p);
            }
        }
    }
}
