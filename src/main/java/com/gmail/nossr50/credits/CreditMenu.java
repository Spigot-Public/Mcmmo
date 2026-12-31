package com.gmail.nossr50.credits;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.gmail.nossr50.util.player.UserManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

/** Per-viewer inventory. The slot map is authoritative even if another plugin changes an item. */
final class CreditMenu implements Listener {
    interface Actions {
        void requestLevels(Player player, SkillType skill);
        void buy(Player player, SkillType skill, long price, BooleanSupplier active, Consumer<Long> finished);
        boolean unlocked(Player player, SkillType skill);
        long price(Player player, SkillType skill);
    }

    private enum Toggle {
        NOTIFICATIONS("Toggles.AbilityNotify", McMMOPlayer::useChatNotifications, McMMOPlayer::toggleChatNotifications),
        ABILITIES("Toggles.AbilityUse", McMMOPlayer::getAbilityUse, McMMOPlayer::toggleAbilityUse);

        final String path;
        final Predicate<McMMOPlayer> enabled;
        final Consumer<McMMOPlayer> apply;

        Toggle(String path, Predicate<McMMOPlayer> enabled, Consumer<McMMOPlayer> toggle) {
            this.path = path;
            this.enabled = enabled;
            this.apply = toggle;
        }
    }

    private static final long REDEEM = -1;
    private final JavaPlugin plugin;
    private final Actions actions;
    private final String title;
    private final String enable;
    private final String disable;
    private final List<String> lockedLore;
    private final boolean displaysPrice;
    private final Icon filler;
    private final Icon[] slots;
    private boolean stopped;

    CreditMenu(JavaPlugin plugin, YamlConfiguration values, Actions actions) {
        this.plugin = plugin;
        this.actions = actions;
        title = color(text(values, "MCMMOInventory.Title"));
        int size = values.getInt("MCMMOInventory.Size");
        if (!values.isInt("MCMMOInventory.Size") || size < 9 || size > 54 || size % 9 != 0) {
            throw new IllegalArgumentException("MCMMOInventory.Size must be a multiple of 9 between 9 and 54");
        }
        slots = new Icon[size];
        enable = text(values, "messages.Enable");
        disable = text(values, "messages.Disable");
        if (!values.isConfigurationSection("LockedSkills") || !values.isList("LockedSkills.Lore")) {
            throw new IllegalArgumentException("Expected a list at LockedSkills.Lore");
        }
        lockedLore = values.getStringList("LockedSkills.Lore");
        displaysPrice = lockedLore.stream().anyMatch(line -> line.contains("%price%"));
        filler = new Icon(values, "MCMMOInventory.DummyItem", null, null,
                flag(values, "MCMMOInventory.DummyItem.Glow"));
        boolean glow = flag(values, "MCMMOInventory.Glow");
        for (Toggle toggle : Toggle.values()) add(values, toggle.path, null, toggle, glow);
        if (!values.isConfigurationSection("Skills")) throw new IllegalArgumentException("Missing Skills section");
        EnumSet<SkillType> seen = EnumSet.noneOf(SkillType.class);
        for (String name : values.getConfigurationSection("Skills").getKeys(false)) {
            SkillType skill;
            try {
                skill = SkillType.valueOf(name.toUpperCase(Locale.ROOT));
            }
            catch (IllegalArgumentException invalid) {
                throw new IllegalArgumentException("Unknown skill at Skills." + name);
            }
            if (skill.isChildSkill()) throw new IllegalArgumentException("Skills." + name + " is a derived skill");
            if (!seen.add(skill)) throw new IllegalArgumentException("Duplicate skill at Skills." + name);
            add(values, "Skills." + name, skill, null, glow);
        }
    }

    private void add(YamlConfiguration values, String path, SkillType skill, Toggle toggle, boolean glow) {
        int slot = values.getInt(path + ".Slot", -1);
        if (!values.isInt(path + ".Slot") || slot < 0 || slot >= slots.length) {
            throw new IllegalArgumentException(path + ".Slot must be between 0 and " + (slots.length - 1));
        }
        if (slots[slot] != null) {
            throw new IllegalArgumentException(path + ".Slot conflicts with " + slots[slot].path + ".Slot at slot " + slot);
        }
        slots[slot] = new Icon(values, path, skill, toggle, glow);
    }

    private static String text(YamlConfiguration values, String path) {
        if (!values.isString(path)) throw new IllegalArgumentException("Expected text at " + path);
        return values.getString(path);
    }

    private static boolean flag(YamlConfiguration values, String path) {
        if (!values.isBoolean(path)) throw new IllegalArgumentException("Expected true or false at " + path);
        return values.getBoolean(path);
    }

    private static String color(String text) {
        return ChatColor.translateAlternateColorCodes('&', text);
    }

    void open(Player player, long credits) {
        if (stopped || !player.isOnline()) return;
        McMMOPlayer profile = CommandUtils.loadedPlayer(player, player);
        if (profile == null) return;
        View view = new View(player.getUniqueId(), slots.length, credits);
        view.inventory = plugin.getServer().createInventory(view, slots.length, title);
        ItemStack dummy = filler.item(filler.name, Collections.emptyList());
        for (int slot = 0; slot < slots.length; slot++) {
            Icon icon = slots[slot];
            ItemStack item = dummy;
            if (icon != null) {
                item = icon.skill == null ? toggleIcon(icon, profile) : skillIcon(player, profile, view, slot);
            }
            view.inventory.setItem(slot, item);
        }
        player.openInventory(view.inventory);
    }

    private ItemStack skillIcon(Player player, McMMOPlayer profile, View view, int slot) {
        Icon icon = slots[slot];
        boolean unlocked = actions.unlocked(player, icon.skill);
        long price = !unlocked && displaysPrice ? actions.price(player, icon.skill) : 0;
        // Only the server-side offer from this particular view can authorize a purchase.
        view.offers[slot] = unlocked ? REDEEM : price;
        List<String> lore = skillLore(unlocked ? icon.lore : lockedLore, profile.getSkillLevel(icon.skill),
                icon.skill.getMaxLevel(), view.credits, unlocked, price);
        return icon.item(icon.name, lore);
    }

    static List<String> skillLore(List<String> source, int level, int cap, long balance,
                                  boolean unlocked, long price) {
        String cost = unlocked ? "" : SkillPurchases.format(price);
        List<String> lines = new ArrayList<>(source.size());
        for (int i = 0; i < source.size(); i++) {
            String line = source.get(i);
            if (line.contains("%price%")) {
                // Removing the price between matching dividers should leave a single divider.
                if (cost.isEmpty()) {
                    if (i > 0 && i + 1 < source.size() && source.get(i - 1).equals(source.get(i + 1))) i++;
                    continue;
                }
                line = line.replace("%price%", cost);
            }
            if (!unlocked && cost.isEmpty()
                    && ChatColor.stripColor(color(line)).trim().equalsIgnoreCase("Click to Buy")) continue;
            lines.add(line.replace("%credits%", Long.toString(balance))
                    .replace("%cap%", Integer.toString(cap)).replace("%level%", Integer.toString(level)));
        }
        return lines;
    }

    private ItemStack toggleIcon(Icon icon, McMMOPlayer profile) {
        boolean current = icon.toggle.enabled.test(profile);
        String status = current ? disable : enable;
        List<String> lore = new ArrayList<>(icon.lore.size());
        for (String line : icon.lore) lore.add(line.replace("%status%", status));
        return icon.item(icon.name.replace("%status%", status), lore);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void click(InventoryClickEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (!(holder instanceof View)) return;
        boolean blocked = event.isCancelled();
        event.setCancelled(true);
        View view = (View) holder;
        int slot = event.getRawSlot();
        if (blocked || stopped || view.closed || view.pending || !(event.getWhoClicked() instanceof Player)
                || !view.owner.equals(event.getWhoClicked().getUniqueId()) || slot < 0 || slot >= slots.length
                || slots[slot] == null || !selectable(event.getClick(), event.getAction())) return;
        Player player = (Player) event.getWhoClicked();
        view.pending = true;
        // Bukkit requires closing a window outside the click transaction.
        plugin.getServer().getScheduler().runTask(plugin, () -> activate(player, view, slot));
    }

    static boolean selectable(ClickType click, InventoryAction action) {
        return (click == ClickType.LEFT || click == ClickType.RIGHT)
                && (action == InventoryAction.PICKUP_ALL || action == InventoryAction.PICKUP_HALF);
    }

    private boolean active(Player player, View view) {
        return !stopped && !view.closed && player.isOnline()
                && player.getOpenInventory().getTopInventory().getHolder() == view;
    }

    private void refreshSkill(Player player, View view, int slot, Long balance) {
        view.pending = false;
        if (!active(player, view)) return;
        McMMOPlayer profile = UserManager.getPlayerIfLoaded(player);
        if (profile == null) return;
        if (balance != null && balance != view.credits) {
            view.credits = balance;
            // Credits may have been given or transferred since this menu opened.
            for (int i = 0; i < slots.length; i++) {
                if (i != slot && view.offers[i] == REDEEM) {
                    view.inventory.setItem(i, skillIcon(player, profile, view, i));
                }
            }
        }
        view.inventory.setItem(slot, skillIcon(player, profile, view, slot));
        player.updateInventory();
    }

    private void activate(Player player, View view, int slot) {
        if (!active(player, view)) return;
        Icon icon = slots[slot];
        if (icon.skill != null) {
            long offer = view.offers[slot];
            if (offer == REDEEM) {
                if (!actions.unlocked(player, icon.skill)) {
                    refreshSkill(player, view, slot, null);
                    return;
                }
                player.closeInventory();
                actions.requestLevels(player, icon.skill);
            } else {
                actions.buy(player, icon.skill, offer, () -> active(player, view),
                        balance -> refreshSkill(player, view, slot, balance));
            }
            return;
        }
        McMMOPlayer profile = UserManager.getPlayerIfLoaded(player);
        if (profile != null && !view.closed) {
            icon.toggle.apply.accept(profile);
            view.inventory.setItem(slot, toggleIcon(icon, profile));
            // 1.8.8 can leave the cancelled transaction's old lore visible on the client.
            player.updateInventory();
        }
        view.pending = false;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof View) event.setCancelled(true);
    }

    @EventHandler
    public void closed(InventoryCloseEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof View) ((View) holder).closed = true;
    }

    void close() {
        stopped = true;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof View) player.closeInventory();
        }
        HandlerList.unregisterAll(this);
    }

    private static final class View implements InventoryHolder {
        final UUID owner;
        final long[] offers;
        long credits;
        Inventory inventory;
        boolean pending;
        boolean closed;

        View(UUID owner, int size, long credits) {
            this.owner = owner;
            this.offers = new long[size];
            this.credits = credits;
        }
        @Override public Inventory getInventory() { return inventory; }
    }

    private static final class Icon {
        final String path;
        final SkillType skill;
        final Toggle toggle;
        final String name;
        final List<String> lore;
        final boolean glow;
        final Material type;
        final short data;

        Icon(YamlConfiguration values, String path, SkillType skill, Toggle toggle, boolean glow) {
            this.path = path;
            this.skill = skill;
            this.toggle = toggle;
            this.glow = glow;
            name = text(values, path + ".Name");
            String key = path + (toggle == null && skill == null ? ".Type" : ".Item");
            String material = text(values, key).trim().toUpperCase(Locale.ROOT);
            data = (short) (material.equals("BLACK_STAINED_GLASS_PANE") ? 15 : 0);
            switch (material) {
                case "BLACK_STAINED_GLASS_PANE": type = Material.STAINED_GLASS_PANE; break;
                case "WATER_BOTTLE": type = Material.POTION; break;
                case "DIAMOND_SHOVEL": type = Material.DIAMOND_SPADE; break;
                default: type = Material.matchMaterial(material);
            }
            if (type == null || type == Material.AIR) {
                throw new IllegalArgumentException("Invalid item at " + key + " (" + material + ")");
            }
            if (values.contains(path + ".Lore") && !values.isList(path + ".Lore")) {
                throw new IllegalArgumentException("Expected a list at " + path + ".Lore");
            }
            lore = values.getStringList(path + ".Lore");
        }

        ItemStack item(String display, List<String> lines) {
            ItemStack item = new ItemStack(type, 1, data);
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(color(display));
            if (!lines.isEmpty()) {
                List<String> colored = new ArrayList<>(lines.size());
                for (String line : lines) colored.add(color(line));
                meta.setLore(colored);
            }
            if (glow) meta.addEnchant(Enchantment.DURABILITY, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS, ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_POTION_EFFECTS);
            item.setItemMeta(meta);
            return item;
        }
    }
}
