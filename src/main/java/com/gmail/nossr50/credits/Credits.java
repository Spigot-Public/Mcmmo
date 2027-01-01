package com.gmail.nossr50.credits;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.datatypes.skills.XPGainReason;
import com.gmail.nossr50.locale.Diagnostic;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.util.EventUtils;
import com.gmail.nossr50.util.commands.CommandTarget;
import com.gmail.nossr50.util.player.UserManager;
import java.io.IOException;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** The menu, chat prompt and commands share one credit account for each player. */
public final class Credits implements Listener, CreditMenu.Actions, AutoCloseable {
    private final mcMMO plugin;
    private final CreditSettings settings;
    private final CreditTasks tasks;
    private final CreditMenu menu;
    private final SkillPurchases purchases;
    private final Map<UUID, Prompt> prompts = new ConcurrentHashMap<>();
    private final Set<UUID> busy = new HashSet<>();
    private final Set<UUID> waitingForMenu = new HashSet<>();

    private static final class Prompt {
        final SkillType skill;
        final String token = UUID.randomUUID().toString();
        final AtomicBoolean claimed = new AtomicBoolean();
        Prompt(SkillType skill) { this.skill = skill; }
    }

    public Credits(mcMMO plugin) throws IOException, InvalidConfigurationException, SQLException {
        this.plugin = plugin;
        settings = CreditSettings.load(plugin);
        menu = new CreditMenu(plugin, settings.values(), this);
        CreditStore db = new CreditStore(plugin.getDataFolder().toPath().resolve("credits.db"));
        tasks = new CreditTasks(plugin, settings, db, (id, balance) -> {
            settings.balanceChanged(id, balance);
            menu.balanceChanged(id, balance);
        });
        try {
            purchases = new SkillPurchases(plugin, settings, tasks);
            for (String record : db.pending()) {
                plugin.getLogger().warning("Check unfinished transaction before adjusting this account: " + record);
            }
            plugin.getServer().getPluginManager().registerEvents(this, plugin);
            plugin.getServer().getPluginManager().registerEvents(menu, plugin);
            for (Player player : plugin.getServer().getOnlinePlayers()) purchases.load(player);
        } catch (SQLException | RuntimeException failure) {
            tasks.close();
            throw failure;
        }
    }

    public TabExecutor command() { return new CreditsCommand(settings, tasks); }

    /** A voucher pays at most once. Notify the listener on the game thread after commit. */
    public void awardHead(Player player, int amount, UUID voucher, Consumer<Boolean> complete, Runnable failed) {
        UUID owner = player.getUniqueId();
        tasks.submit(player, db -> {
            boolean paid = db.awardHead(owner, amount, voucher);
            return () -> complete.accept(paid);
        }, () -> {
            plugin.getLogger().warning(Diagnostic.HEADS_REDEEM_FAILED.format(voucher));
            failed.run();
        });
    }

    public void open(CommandSender sender) {
        showMenu(sender, false);
    }

    private static boolean inventoryFree(Player player) {
        InventoryType type = player.getOpenInventory().getType();
        return type == InventoryType.CRAFTING || type == InventoryType.CREATIVE;
    }

    private void finishOperation(UUID id) {
        busy.remove(id);
        if (!waitingForMenu.remove(id)) return;
        Player player = plugin.getServer().getPlayer(id);
        if (player != null && player.isOnline() && inventoryFree(player)) showMenu(player, true);
    }

    private void showMenu(CommandSender sender, boolean deferred) {
        CommandTarget target = CommandTarget.self(sender);
        if (target == null) return;
        Player player = target.player();
        UUID id = player.getUniqueId();
        prompts.remove(id);
        if (busy.contains(id)) {
            // Coalesce explicit reopen requests while an earlier transaction finishes.
            if (inventoryFree(player)) waitingForMenu.add(id);
            else settings.send(player, "Pending", "", 0);
            return;
        }
        tasks.submit(player, db -> {
            long balance = db.balance(id);
            Set<String> owned = db.unlocked(id);
            return () -> {
                if (player.isOnline() && UserManager.getPlayerIfLoaded(player) == target.online()
                        && !busy.contains(id) && (!deferred || inventoryFree(player))) {
                    purchases.remember(id, owned);
                    settings.opened(id, balance);
                    menu.open(player, balance);
                }
            };
        });
    }

    public boolean owns(UUID player, SkillType skill) {
        return purchases.owns(player, skill);
    }

    @Override public long price(Player player, SkillType skill) {
        return purchases.price(player, skill);
    }

    @Override public boolean unlocked(Player player, SkillType skill) {
        return skill.getPermissions(player);
    }

    @Override public void buy(Player player, SkillType skill, long offer, BooleanSupplier active,
                              Consumer<Long> finished) {
        UUID id = player.getUniqueId();
        if (offer <= 0 || purchases.price(player, skill) != offer) {
            if (!unlocked(player, skill)) settings.skillMessage(player, "Locked", skill, 0, 0);
            finished.accept(null);
            return;
        }
        if (!busy.add(id)) {
            finished.accept(null);
            return;
        }
        purchases.buy(player, skill, offer, active, balance -> {
            finishOperation(id);
            finished.accept(balance);
        });
    }

    @Override public void requestLevels(Player player, SkillType skill) {
        UUID id = player.getUniqueId();
        McMMOPlayer user = UserManager.getPlayerIfLoaded(player);
        if (user == null || !player.isOnline() || skill.isChildSkill()) return;
        if (busy.contains(id)) {
            settings.skillMessage(player, "Pending", skill, 0, 0);
            return;
        }
        if (!unlocked(player, skill)) {
            settings.skillMessage(player, "Locked", skill, 0, 0);
            return;
        }
        if (!fits(user, skill, 1)) {
            settings.skillMessage(player, "MaxLevel", skill, 0, 0);
            return;
        }
        Prompt prompt = new Prompt(skill);
        prompts.put(id, prompt);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> cancel(player, prompt), 1200L);
        RedeemLink.send(player, settings.redemptionPrompt(player, skill), prompt.token);
    }

    /** A chat link is valid only for the player and the exact prompt that received it. */
    public void cancelRedemption(Player player, String token) {
        Prompt prompt = prompts.get(player.getUniqueId());
        if (prompt != null && prompt.token.equals(token)) cancel(player, prompt);
    }

    private void cancel(Player player, Prompt prompt) {
        if (prompts.remove(player.getUniqueId(), prompt) && player.isOnline()) {
            settings.skillMessage(player, "Cancelled", prompt.skill, 0, 0);
        }
    }

    private static boolean fits(McMMOPlayer user, SkillType skill, long count) {
        long personal = (long) skill.getMaxLevel() - user.getSkillLevel(skill);
        long overall = (long) Config.getInstance().getPowerLevelCap() - user.getPowerLevel();
        return count > 0 && count <= personal && count <= overall;
    }

    // Only level redemption uses chat. Buying a skill never captures chat input.
    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        UUID id = player.getUniqueId();
        Prompt prompt = prompts.get(id);
        if (prompt == null) return;
        String text = event.getMessage().trim();
        boolean cancelled = event.isCancelled();
        event.setCancelled(true);
        try {
            event.getRecipients().clear();
        } catch (UnsupportedOperationException immutableRecipients) {
            // Bukkit permits immutable recipients. Cancellation still suppresses delivery.
        }
        if (cancelled || !prompt.claimed.compareAndSet(false, true)) return;
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (prompts.get(id) != prompt || !player.isOnline()) return;
            if (text.equalsIgnoreCase("cancel")) {
                cancel(player, prompt);
                return;
            }
            long count = CreditsCommand.amount(text);
            if (count <= 0) {
                prompt.claimed.set(false);
                settings.skillMessage(player, CreditsCommand.amountError(text), prompt.skill, 0, 0);
                return;
            }
            prompts.remove(id, prompt);
            redeem(player, prompt.skill, count);
        });
    }

    private void redeem(Player player, SkillType skill, long amount) {
        UUID id = player.getUniqueId();
        McMMOPlayer user = UserManager.getPlayerIfLoaded(player);
        if (user == null || !unlocked(player, skill)) {
            settings.skillMessage(player, "Locked", skill, amount, 0);
            return;
        }
        if (!fits(user, skill, amount)) {
            settings.skillMessage(player, "MaxLevel", skill, amount, 0);
            return;
        }
        if (!busy.add(id)) {
            settings.skillMessage(player, "Pending", skill, amount, 0);
            return;
        }
        int before = user.getSkillLevel(skill);
        int count = (int) amount;
        tasks.reserve(player, skill.name(), before, count, () -> {
            boolean applied = false;
            try {
                if (player.isOnline() && UserManager.getPlayerIfLoaded(player) == user
                        && unlocked(player, skill) && user.getSkillLevel(skill) == before && fits(user, skill, amount)) {
                    applied = apply(user, skill, before, count);
                }
            } finally {
                settle(player, user.getProfile(), skill, count, applied);
            }
        }, () -> finishOperation(id));
    }

    private boolean apply(McMMOPlayer user, SkillType skill, int before, int count) {
        PlayerProfile profile = user.getProfile();
        // Keep partial progress. A cancelled level event rolls the level back and restores this XP.
        synchronized (profile) {
            float xp = profile.getSkillXpLevelRaw(skill);
            profile.modifySkill(skill, before + count);
            profile.setSkillXpLevel(skill, xp);
            try {
                return EventUtils.handleLevelChangeEvent(user.getPlayer(), skill, count, xp, true, XPGainReason.COMMAND);
            } catch (RuntimeException | LinkageError failure) {
                profile.modifySkill(skill, before);
                profile.setSkillXpLevel(skill, xp);
                plugin.getLogger().log(Level.SEVERE, "Could not apply a credit redemption for " + user.getPlayer().getUniqueId(), failure);
                return false;
            }
        }
    }

    private void settle(Player player, PlayerProfile profile, SkillType skill, int count, boolean applied) {
        UUID id = player.getUniqueId();
        tasks.settle(player, db -> {
            // Never refund an ambiguous save. A pending reservation prevents a second spend.
            if (applied && !profile.saveChecked()) throw new SQLException("Check pending level save for " + id);
            db.finish(id, applied);
            return () -> {
                finishOperation(id);
                if (player.isOnline()) settings.skillMessage(player, applied ? "CreditsRemoved" : "Cancelled", skill, count, 0);
            };
        }, () -> finishOperation(id));
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        purchases.load(event.getPlayer());
    }

    @EventHandler public void onQuit(PlayerQuitEvent event) {
        settings.forget(event.getPlayer().getUniqueId());
        menu.forget(event.getPlayer().getUniqueId());
        purchases.forget(event.getPlayer().getUniqueId());
        prompts.remove(event.getPlayer().getUniqueId());
        waitingForMenu.remove(event.getPlayer().getUniqueId());
    }

    @Override public void close() {
        prompts.clear();
        waitingForMenu.clear();
        HandlerList.unregisterAll(this);
        try {
            menu.close();
        } finally {
            tasks.close();
            busy.clear();
        }
    }
}
