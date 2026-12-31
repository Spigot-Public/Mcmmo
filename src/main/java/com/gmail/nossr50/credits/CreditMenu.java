package com.gmail.nossr50.credits;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.gmail.nossr50.util.player.UserManager;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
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
import org.bukkit.scheduler.BukkitTask;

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
    static final long REFRESH_TICKS = 20L;
    private final Map<UUID, View> viewers = new HashMap<>();
    private BukkitTask refreshTask;
    private final JavaPlugin plugin;
    private final Actions actions;
    private final String title;
    private final String enable;
    private final String disable;
    private final List<String> lockedLines;
    private final Icon filler;
    private final Icon[] slots;
    private boolean stopped;

    CreditMenu(JavaPlugin plugin, YamlConfiguration values, Actions actions) {
        this.plugin = plugin;
        this.actions = actions;
        title = text(values, "MCMMOInventory.Title");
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
        lockedLines = values.getStringList("LockedSkills.Lore");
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
        return CreditText.normalize(values.getString(path));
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
        CreditText heading = genericText(profile, player, credits);
        view.inventory = plugin.getServer().createInventory(view, slots.length, color(heading.render(title)));
        for (int slot = 0; slot < slots.length; slot++) {
            if (slots[slot] != null) view.buttons[slot] = new Button();
        }
        renderButtons(player, view);
        player.openInventory(view.inventory);
        if (!active(player, view)) return;
        viewers.put(view.owner, view);
        if (refreshTask == null) {
            refreshTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::refreshOpen,
                    REFRESH_TICKS, REFRESH_TICKS);
        }
    }

    // Called on the main thread, in commit order. A pending click keeps its original offer.
    void balanceChanged(UUID owner, long balance) {
        View view = viewers.get(owner);
        if (view == null || view.credits == balance) return;
        view.credits = balance;
        if (!view.pending) refresh(view);
    }

    private void refreshOpen() {
        Iterator<View> iterator = viewers.values().iterator();
        while (iterator.hasNext()) {
            View view = iterator.next();
            if (!refresh(view)) iterator.remove();
        }
        stopIfEmpty();
    }

    private boolean refresh(View view) {
        Player player = plugin.getServer().getPlayer(view.owner);
        if (player == null || !active(player, view)) return false;
        // Legacy clients can otherwise show old lore until the next container scan.
        if (!view.pending && renderButtons(player, view)) player.updateInventory();
        return true;
    }

    private boolean renderButtons(Player player, View view) {
        McMMOPlayer profile = UserManager.getPlayerIfLoaded(player);
        if (profile == null) return false;
        // All filler slots share one template. Rebuild the item once if its inputs changed.
        boolean changed = view.filler.changed(filler.lore, profile, 0, 0, 0, view.credits);
        ItemStack dummy = changed ? genericIcon(filler, profile, player, view.credits, "") : null;
        for (int slot = 0; slot < slots.length; slot++) {
            if (view.buttons[slot] != null) changed |= render(player, profile, view, slot);
            else if (dummy != null) view.inventory.setItem(slot, dummy);
        }
        return changed;
    }

    private boolean render(Player player, McMMOPlayer profile, View view, int slot) {
        Icon icon = slots[slot];
        Button button = view.buttons[slot];
        if (icon.toggle != null) {
            boolean enabled = icon.toggle.enabled.test(profile);
            if (!button.changed(icon.lore, profile, enabled ? 1 : 0, 0, 0, view.credits)) return false;
            view.inventory.setItem(slot, genericIcon(icon, profile, player, view.credits, enabled ? disable : enable));
            return true;
        }
        boolean unlocked = actions.unlocked(player, icon.skill);
        Lore lore = unlocked ? icon.lore : icon.locked;
        long price = !unlocked && lore.price ? actions.price(player, icon.skill) : 0;
        int level = lore.level ? profile.getSkillLevel(icon.skill) : 0;
        int cap = lore.cap ? icon.skill.getMaxLevel() : 0;
        if (!button.changed(lore, profile, unlocked ? REDEEM : price, level, cap, view.credits)) return false;
        CreditText text = new CreditText(profile, player.getName(), view.credits, view.credits,
                icon.skill, level, cap, price);
        List<String> lines = skillLore(lore.lines, text, unlocked, price);
        view.inventory.setItem(slot, icon.item(text.render(icon.name), lines));
        return true;
    }

    static List<String> skillLore(List<String> source, int level, int cap, long balance,
                                  boolean unlocked, long price) {
        CreditText text = new CreditText(null, "", balance, balance, null, level, cap, unlocked ? 0 : price);
        return skillLore(source, text, unlocked, price);
    }

    private static List<String> skillLore(List<String> source, CreditText text, boolean unlocked, long price) {
        boolean offSale = unlocked || price <= 0;
        List<String> lines = new ArrayList<>(source.size());
        for (int i = 0; i < source.size(); i++) {
            String line = source.get(i);
            if (offSale && line.contains("%price%") && !line.replace("%price%", "").contains("%")) {
                // Removing a price between matching dividers should leave one divider.
                if (i > 0 && i + 1 < source.size() && source.get(i - 1).equals(source.get(i + 1))) i++;
                continue;
            }
            if (!unlocked && offSale
                    && ChatColor.stripColor(color(line)).trim().equalsIgnoreCase("Click to Buy")) continue;
            lines.add(text.render(line));
        }
        return lines;
    }

    private static CreditText genericText(McMMOPlayer profile, Player player, long credits) {
        return new CreditText(profile, player.getName(), credits, credits, null, -1, -1, 0);
    }

    private static ItemStack genericIcon(Icon icon, McMMOPlayer profile, Player player, long credits, String status) {
        CreditText text = genericText(profile, player, credits);
        List<String> lore = new ArrayList<>(icon.lore.lines.size());
        for (String line : icon.lore.lines) lore.add(text.render(line.replace("%status%", status)));
        return icon.item(text.render(icon.name.replace("%status%", status)), lore);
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
        long offer = view.buttons[slot].offer;
        view.pending = true;
        // Bukkit requires closing a window outside the click transaction.
        plugin.getServer().getScheduler().runTask(plugin, () -> activate(player, view, slot, offer));
    }

    static boolean selectable(ClickType click, InventoryAction action) {
        return (click == ClickType.LEFT || click == ClickType.RIGHT)
                && (action == InventoryAction.PICKUP_ALL || action == InventoryAction.PICKUP_HALF);
    }

    private boolean active(Player player, View view) {
        return !stopped && !view.closed && player.isOnline()
                && player.getOpenInventory().getTopInventory().getHolder() == view;
    }

    private void finishClick(Player player, View view) {
        view.pending = false;
        if (!active(player, view)) return;
        renderButtons(player, view);
        // 1.8.8 can leave old lore on the cursor after a cancelled click.
        player.updateInventory();
    }

    private void activate(Player player, View view, int slot, long offer) {
        if (!active(player, view)) return;
        Icon icon = slots[slot];
        if (icon.skill != null) {
            if (offer == REDEEM) {
                if (!actions.unlocked(player, icon.skill)) {
                    finishClick(player, view);
                    return;
                }
                player.closeInventory();
                actions.requestLevels(player, icon.skill);
            } else if (!view.buttons[slot].acceptsOffer(offer)) {
                // The client may still be clicking the former Redeem button. Show the new
                // price and require a fresh click before any money can be withdrawn.
                finishClick(player, view);
            } else {
                actions.buy(player, icon.skill, offer, () -> active(player, view), balance -> {
                    if (balance != null) view.credits = balance;
                    finishClick(player, view);
                });
            }
            return;
        }
        McMMOPlayer profile = UserManager.getPlayerIfLoaded(player);
        if (profile != null) icon.toggle.apply.accept(profile);
        finishClick(player, view);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void drag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof View) event.setCancelled(true);
    }

    @EventHandler
    public void closed(InventoryCloseEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof View) {
            View view = (View) holder;
            view.closed = true;
            viewers.remove(view.owner, view);
            stopIfEmpty();
        }
    }

    void forget(UUID player) {
        View view = viewers.remove(player);
        if (view != null) view.closed = true;
        stopIfEmpty();
    }

    private void stopIfEmpty() {
        if (refreshTask != null && viewers.isEmpty()) {
            refreshTask.cancel();
            refreshTask = null;
        }
    }

    void close() {
        stopped = true;
        viewers.clear();
        stopIfEmpty();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof View) player.closeInventory();
        }
        HandlerList.unregisterAll(this);
    }

    // Compare primitive inputs so an idle menu creates no new item stacks or lore lists.
    static final class Button {
        long offer = Long.MIN_VALUE;
        private boolean changedPrice;
        private long credits;
        private int level;
        private int cap;

        private int[] otherSkills;

        boolean changed(Lore lore, McMMOPlayer profile, long offer, int level, int cap, long credits) {
            boolean changed = update(offer, level, cap, lore.credits ? credits : 0);
            if (lore.references.length == 0) return changed;
            int length = lore.references.length * 2;
            if (otherSkills == null || otherSkills.length != length) {
                otherSkills = new int[length];
                changed = true;
            }
            int i = 0;
            for (SkillType named : lore.references) {
                int value = profile.getSkillLevel(named);
                int limit = named.getMaxLevel();
                changed |= otherSkills[i] != value || otherSkills[i + 1] != limit;
                otherSkills[i++] = value;
                otherSkills[i++] = limit;
            }
            return changed;
        }

        boolean update(long offer, int level, int cap, long credits) {
            if (this.offer == offer && this.level == level && this.cap == cap && this.credits == credits) return false;
            if (this.offer != offer) changedPrice = this.offer != Long.MIN_VALUE && offer > 0;
            this.offer = offer;
            this.level = level;
            this.cap = cap;
            this.credits = credits;
            return true;
        }

        boolean acceptsOffer(long clicked) {
            if (clicked != offer) return false;
            if (!changedPrice) return true;
            changedPrice = false;
            return false;
        }
    }

    private static final class Lore {
        final List<String> lines;
        final boolean level, cap, credits, price;
        final SkillType[] references;

        Lore(String name, List<String> source, boolean generic) {
            lines = new ArrayList<>(source.size());
            for (String line : source) lines.add(CreditText.normalize(line));
            String fields = name + "\n" + String.join("\n", lines);
            level = fields.contains("%level%");
            cap = fields.contains("%cap%");
            credits = fields.contains("%credits%") || fields.contains("%amount%");
            price = fields.contains("%price%");
            List<SkillType> named = new ArrayList<>();
            for (SkillType skill : SkillType.NON_CHILD_SKILLS) {
                String suffix = "_" + skill.name().toLowerCase(Locale.ROOT) + "%";
                if ((generic && cap) || fields.contains("%level" + suffix) || fields.contains("%cap" + suffix)) {
                    named.add(skill);
                }
            }
            references = named.toArray(new SkillType[named.size()]);
        }
    }

    private static final class View implements InventoryHolder {
        final UUID owner;
        final Button[] buttons;
        final Button filler = new Button();
        long credits;
        Inventory inventory;
        boolean pending;
        boolean closed;

        View(UUID owner, int size, long credits) {
            this.owner = owner;
            this.buttons = new Button[size];
            this.credits = credits;
        }
        @Override public Inventory getInventory() { return inventory; }
    }

    private final class Icon {
        final String path;
        final SkillType skill;
        final Toggle toggle;
        final String name;
        final Lore lore, locked;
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
            String fields = toggle == null ? name : name + "\n" + enable + "\n" + disable;
            lore = new Lore(fields, values.getStringList(path + ".Lore"), skill == null);
            locked = skill == null ? null : new Lore(name, lockedLines, false);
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
