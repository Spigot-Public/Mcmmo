package com.gmail.nossr50.skills.heads;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.security.GeneralSecurityException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import java.util.logging.Level;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Wolf;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockDispenseEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.player.UserManager;

/** Optional, non-destructive PvP rewards. All access runs on the server thread. */
public final class HeadRewards implements Listener {
    private final JavaPlugin plugin;
    private final ConfigurationSection config;
    private final Path folder;
    private HeadToken tokens;
    private double percentage;
    private double chance;
    private long cooldown;
    private boolean warned;

    public HeadRewards(JavaPlugin plugin) {
        this.plugin = plugin;
        this.folder = plugin.getDataFolder().toPath().resolve("head-rewards");
        this.config = plugin.getConfig().getConfigurationSection("Head_Rewards");
        if (config == null || !config.getBoolean("Enabled", false)) {
            return;
        }
        try {
            percentage = percent("Percentage", 15.0);
            chance = percent("Drop_Chance", 10.0);
            if (config.contains("Cooldown_Seconds") && !config.isInt("Cooldown_Seconds")) {
                throw new IllegalArgumentException("Head_Rewards.Cooldown_Seconds must be a nonnegative integer");
            }
            cooldown = 1000L * config.getInt("Cooldown_Seconds", 3600);
            if (cooldown < 0) {
                throw new IllegalArgumentException("Head_Rewards.Cooldown_Seconds cannot be negative");
            }
            tokens = new HeadToken(folder);
            plugin.getServer().getPluginManager().registerEvents(this, plugin);
        }
        catch (IOException | GeneralSecurityException | IllegalArgumentException e) {
            plugin.getLogger().log(Level.SEVERE, LocaleLoader.getString("Console.Heads.EnableFailed"), e);
        }
    }

    private double percent(String key, double fallback) {
        Object value = config.get(key, fallback);
        double result = value instanceof Number ? ((Number) value).doubleValue() : Double.NaN;
        if (!(result >= 0 && result <= 100)) {
            throw new IllegalArgumentException("Head_Rewards." + key + " must be a number between 0 and 100");
        }
        return result;
    }

    public void close() {
        HandlerList.unregisterAll(this);
    }

    static int reward(long levels, double percentage) {
        return (int) Math.floor(levels * percentage / 100.0);
    }

    private int credits(Player victim) {
        McMMOPlayer data = UserManager.getPlayer(victim);
        long levels = 0;
        for (SkillType skill : SkillType.NON_CHILD_SKILLS) {
            if (skill != SkillType.TAMING && SkillType.COMBAT_SKILLS.contains(skill)) {
                continue;
            }
            if (skill.getPermissions(victim)) {
                levels += Math.max(0, data.getSkillLevel(skill));
            }
        }
        return reward(levels, percentage);
    }

    private static Player killer(Player victim) {
        // getKiller alone also credits falls and other environmental deaths
        // after a recent hit. Require a real player or their projectile/wolf.
        EntityDamageEvent cause = victim.getLastDamageCause();
        if (!(cause instanceof EntityDamageByEntityEvent) || cause.isCancelled() || cause.getFinalDamage() <= 0) {
            return null;
        }
        Entity source = ((EntityDamageByEntityEvent) cause).getDamager();
        Object owner = source;
        if (source instanceof Projectile) {
            owner = ((Projectile) source).getShooter();
        }
        else if (source instanceof Wolf) {
            owner = ((Wolf) source).getOwner();
        }
        // The last damage event can outlive the PvP attribution window.
        // A tamed wolf has its own damage source on the 1.8 server.
        if (!(owner instanceof Player) || (!(source instanceof Wolf) && !owner.equals(victim.getKiller()))) {
            return null;
        }
        return (Player) owner;
    }

    private static boolean eligible(Player player) {
        return player != null && player.isOnline() && !Misc.isNPCEntity(player)
                && player.getGameMode() != GameMode.CREATIVE && player.getGameMode() != GameMode.SPECTATOR;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        if (event.getKeepInventory() || !eligible(victim) || !victim.getWorld().getPVP()
                || !UserManager.hasPlayerDataKey(victim) || ThreadLocalRandom.current().nextDouble(100) >= chance) {
            return;
        }
        Player killer = killer(victim);
        if (!eligible(killer) || victim.getUniqueId().equals(killer.getUniqueId())) {
            return;
        }
        int amount = credits(victim);
        if (amount <= 0 || provider() == null) {
            return;
        }
        try {
            Path lastDrop = folder.resolve(victim.getUniqueId().toString() + ".cooldown");
            long now = System.currentTimeMillis();
            if (cooldown > 0 && Files.exists(lastDrop) && now - Files.getLastModifiedTime(lastDrop).toMillis() < cooldown) {
                return;
            }
            ItemStack item = head(victim, amount);
            if (cooldown > 0) {
                if (Files.notExists(lastDrop)) {
                    Files.createFile(lastDrop);
                }
                Files.setLastModifiedTime(lastDrop, FileTime.fromMillis(now));
            }
            event.getDrops().add(item);
        }
        catch (IOException e) {
            plugin.getLogger().log(Level.WARNING, LocaleLoader.getString("Console.Heads.CooldownFailed"), e);
        }
    }

    private ItemStack head(Player victim, int amount) {
        ItemStack item = new ItemStack(Material.SKULL_ITEM, 1, (short) 3);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        String name = victim.getName();
        meta.setOwner(name);
        meta.setDisplayName(format(LocaleLoader.getString("Head_Rewards.Name"), name, amount));
        List<String> lore = new ArrayList<>();
        for (String line : LocaleLoader.getLines("Head_Rewards.Lore")) {
            lore.add(format(line, name, amount));
        }
        if (lore.isEmpty()) {
            lore.add("");
        }
        int last = lore.size() - 1;
        lore.set(last, lore.get(last) + tokens.issue(victim.getUniqueId(), amount));
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static String marker(ItemStack item) {
        if (item != null && item.getType() == Material.SKULL_ITEM && item.getDurability() == 3 && item.hasItemMeta()) {
            List<String> lore = item.getItemMeta().getLore();
            if (lore != null) {
                for (String line : lore) {
                    if (HeadToken.marked(line)) {
                        return line;
                    }
                }
            }
        }
        return null;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        // 1.8 marks air clicks as cancelled even when using the item is allowed.
        String line = marker(event.getItem());
        if (line == null || event.useItemInHand() == Event.Result.DENY) {
            return;
        }
        event.setCancelled(true);
        Player player = event.getPlayer();
        ItemStack held = player.getItemInHand();
        if (!eligible(player) || !line.equals(marker(held))) {
            return;
        }
        HeadToken.Voucher voucher = tokens.verify(line);
        if (voucher == null || held.getAmount() != 1) {
            message(player, "Invalid", null, 0);
            return;
        }
        Player victim = plugin.getServer().getPlayer(voucher.victim);
        String owner = victim == null ? ((SkullMeta) held.getItemMeta()).getOwner() : victim.getName();
        if (player.getUniqueId().equals(voucher.victim)) {
            message(player, "Own_Head", owner, voucher.credits);
            return;
        }
        Plugin gui = provider();
        if (gui != null) {
            try {
                Method used = gui.getClass().getMethod("hasAwardedHead", UUID.class);
                if (Boolean.TRUE.equals(used.invoke(gui, voucher.id))) {
                    message(player, "Invalid", owner, 0);
                    return;
                }
                if (Boolean.TRUE.equals(awardMethod(gui).invoke(gui, player.getUniqueId(), voucher.credits, voucher.id))) {
                    if (line.equals(marker(player.getItemInHand()))) {
                        player.setItemInHand(null);
                    }
                    message(player, "Redeemed", owner, voucher.credits);
                    return;
                }
            }
            catch (ReflectiveOperationException | LinkageError e) {
                plugin.getLogger().log(Level.WARNING, LocaleLoader.getString("Console.Heads.RedeemFailed", voucher.id), e);
            }
        }
        message(player, "Unavailable", owner, voucher.credits);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (marker(event.getItemInHand()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDispense(BlockDispenseEvent event) {
        if (marker(event.getItem()) != null) {
            event.setCancelled(true);
        }
    }

    private Method awardMethod(Plugin gui) throws NoSuchMethodException {
        return gui.getClass().getMethod("awardHeadCredits", UUID.class, int.class, UUID.class);
    }

    // GuiRedeemMCMMO loads after MCMMO. Resolve lazily and check for both
    // methods before issuing rewards so an older GUI cannot create dead items.
    private Plugin provider() {
        Plugin gui = plugin.getServer().getPluginManager().getPlugin("GuiRedeemMCMMO");
        if (gui != null && gui.isEnabled()) {
            try {
                if (awardMethod(gui).getReturnType() == boolean.class
                        && gui.getClass().getMethod("hasAwardedHead", UUID.class).getReturnType() == boolean.class) {
                    warned = false;
                    return gui;
                }
            }
            catch (NoSuchMethodException | LinkageError ignored) {
                // Report a missing or incompatible provider once below.
            }
        }
        if (!warned) {
            warned = true;
            plugin.getLogger().warning(LocaleLoader.getString("Console.Heads.MissingProvider"));
        }
        return null;
    }

    private static String format(String text, String owner, int credits) {
        return text
                .replace("%victim%", owner == null ? "" : owner).replace("%credits%", Integer.toString(credits));
    }

    private void message(Player player, String key, String owner, int credits) {
        String text = LocaleLoader.getString("Head_Rewards.Messages." + key);
        if (!text.trim().isEmpty()) {
            player.sendMessage(format(text, owner, credits));
        }
    }
}
