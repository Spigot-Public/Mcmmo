package com.gmail.nossr50.util;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.util.Vector;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.CommandMessages;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.runnables.items.ChimaeraWingWarmup;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.skills.CombatUtils;
import com.gmail.nossr50.util.skills.SkillUtils;

public final class ChimaeraWing {
    private ChimaeraWing() {}

    /**
     * Check for item usage.
     *
     * @param player Player whose item usage to check
     */
    public static void activationCheck(Player player) {
        if (!Config.getInstance().getChimaeraEnabled()) {
            return;
        }

        ItemStack inHand = player.getItemInHand();

        if (!ItemUtils.isChimaeraWing(inHand)) {
            return;
        }

        if (!Permissions.chimaeraWing(player)) {
            CommandMessages.noPermission(player);
            return;
        }

        if (CombatAccess.blocked(player)) {
            return;
        }

        McMMOPlayer skillPlayer = UserManager.getPlayer(player);

        if (skillPlayer.getTeleportCommenceLocation() != null) {
            return;
        }

        int amount = inHand.getAmount();

        if (amount < Config.getInstance().getChimaeraUseCost()) {
            player.sendMessage(LocaleLoader.getString("Skills.NeedMore", LocaleLoader.getString("Item.ChimaeraWing.Name")));
            return;
        }

        long lastTeleport = skillPlayer.getChimeraWingLastUse();
        int cooldown = Config.getInstance().getChimaeraCooldown();

        if (cooldown > 0) {
            int timeRemaining = SkillUtils.calculateTimeLeft(lastTeleport * Misc.TIME_CONVERSION_FACTOR, cooldown, player);

            if (timeRemaining > 0) {
                player.sendMessage(LocaleLoader.getString("Item.Generic.Wait", timeRemaining));
                return;
            }
        }

        long recentlyHurt = skillPlayer.getRecentlyHurt();
        int hurtCooldown = Config.getInstance().getChimaeraRecentlyHurtCooldown();

        if (hurtCooldown > 0) {
            int timeRemaining = SkillUtils.calculateTimeLeft(recentlyHurt * Misc.TIME_CONVERSION_FACTOR, hurtCooldown, player);

            if (timeRemaining > 0) {
                player.sendMessage(LocaleLoader.getString("Item.Injured.Wait", timeRemaining));
                return;
            }
        }

        Location location = player.getLocation();

        if (Config.getInstance().getChimaeraPreventUseUnderground()) {
            if (location.getY() < player.getWorld().getHighestBlockYAt(location)) {
                // The configured underground misfire is an intentional penalty.
                consume(player, player.getInventory().getHeldItemSlot(), inHand, Config.getInstance().getChimaeraUseCost());
                player.sendMessage(LocaleLoader.getString("Item.ChimaeraWing.Fail"));
                player.setVelocity(new Vector(0, 0.5D, 0));
                int maxDamage = (int) (player.getHealth() - 10);
                if (maxDamage > 0) {
                    CombatUtils.dealDamage(player, Misc.getRandom().nextInt(maxDamage));
                }
                skillPlayer.actualizeChimeraWingLastUse();
                return;
            }
        }

        skillPlayer.setTeleportCommenceLocation(location);
        new ChimaeraWingWarmup(skillPlayer).begin(Config.getInstance().getChimaeraWarmup());
    }

    public static void chimaeraExecuteTeleport(McMMOPlayer skillPlayer, Location origin, int slot) {
        Player player = skillPlayer.getPlayer();
        Location destination = Config.getInstance().getChimaeraUseBedSpawn() ? player.getBedSpawnLocation() : null;
        if (destination == null) {
            destination = player.getWorld().getSpawnLocation();
            if (destination.getBlock().getType() != Material.AIR) {
                destination = player.getWorld().getHighestBlockAt(destination).getLocation();
            }
        }

        if (!teleportAndConsume(player, destination, slot, Config.getInstance().getChimaeraUseCost())) {
            return;
        }
        skillPlayer.actualizeChimeraWingLastUse();

        if (Config.getInstance().getChimaeraSoundEnabled()) {
            Misc.playSound(player, origin, Sound.BAT_TAKEOFF, Misc.BAT_VOLUME, Misc.BAT_PITCH);
        }

        player.sendMessage(LocaleLoader.getString("Item.ChimaeraWing.Pass"));
    }

    static boolean teleportAndConsume(Player player, Location destination, int slot, int cost) {
        PlayerInventory inventory = player.getInventory();
        ItemStack wing = inventory.getItem(slot);
        if (inventory.getHeldItemSlot() != slot || !ItemUtils.isChimaeraWing(wing) || wing.getAmount() < cost) {
            player.sendMessage(LocaleLoader.getString("Skills.NeedMore", LocaleLoader.getString("Item.ChimaeraWing.Name")));
            return false;
        }

        // Teleport listeners can cancel the move, change the held slot or replace the stack.
        ItemStack before = wing.clone();
        if (!player.teleport(destination)) {
            return false;
        }
        ItemStack current = inventory.getItem(slot);
        if (before.isSimilar(current) && current.getAmount() >= cost) {
            consume(player, slot, current, cost);
        }
        return true;
    }

    private static void consume(Player player, int slot, ItemStack wing, int cost) {
        ItemStack remaining = null;
        if (wing.getAmount() > cost) {
            remaining = wing.clone();
            remaining.setAmount(wing.getAmount() - cost);
        }
        player.getInventory().setItem(slot, remaining);
        player.updateInventory();
    }

    public static ItemStack getChimaeraWing(int amount) {
        ItemStack itemStack = new ItemStack(Config.getInstance().getChimaeraItem(), amount);

        ItemMeta itemMeta = itemStack.getItemMeta();
        itemMeta.setDisplayName(ChatColor.GOLD + LocaleLoader.getString("Item.ChimaeraWing.Name"));

        List<String> itemLore = new ArrayList<String>();
        itemLore.add(ItemMarker.WING.line());
        itemLore.add(LocaleLoader.getString("Item.ChimaeraWing.Lore"));
        itemMeta.setLore(itemLore);

        itemStack.setItemMeta(itemMeta);
        return itemStack;
    }

    public static ShapelessRecipe getChimaeraWingRecipe() {
        Material ingredient = Config.getInstance().getChimaeraItem();
        int amount = Config.getInstance().getChimaeraRecipeCost();

        ShapelessRecipe chimeraWing = new ShapelessRecipe(getChimaeraWing(1));
        chimeraWing.addIngredient(amount, ingredient);
        return chimeraWing;
    }
}
