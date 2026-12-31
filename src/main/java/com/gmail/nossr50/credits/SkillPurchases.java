package com.gmail.nossr50.credits;

import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.util.VaultEconomy.Payment;
import com.gmail.nossr50.util.player.UserManager;
import java.sql.SQLException;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.logging.Level;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/** The game thread handles Vault. The credit worker records intent and completion separately. */
final class SkillPurchases {
    private final mcMMO plugin;
    private final CreditSettings settings;
    private final CreditTasks tasks;
    private final Map<SkillType, Long> prices;
    private final Map<UUID, Set<String>> owned = new ConcurrentHashMap<>();

    SkillPurchases(mcMMO plugin, CreditSettings settings, CreditTasks tasks) {
        this.plugin = plugin;
        this.settings = settings;
        this.tasks = tasks;
        prices = readPrices(settings.values(), plugin.getLogger()::warning);
    }

    static Map<SkillType, Long> readPrices(ConfigurationSection root, Consumer<String> warning) {
        Map<SkillType, Long> prices = new EnumMap<>(SkillType.class);
        ConfigurationSection entries = root.getConfigurationSection("Prices");
        if (entries == null) {
            if (root.contains("Prices")) warning.accept("Expected a section at Credits.yml Prices. Skill sales are disabled.");
            return prices;
        }
        Set<SkillType> seen = EnumSet.noneOf(SkillType.class);
        for (String name : entries.getKeys(false)) {
            SkillType skill;
            try {
                skill = SkillType.valueOf(name.toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException unknown) {
                warning.accept("Unknown skill at Credits.yml Prices." + name);
                continue;
            }
            if (skill.isChildSkill() || !seen.add(skill)) {
                prices.remove(skill);
                warning.accept("Duplicate or derived skill at Credits.yml Prices." + name + ". This skill is off sale.");
                continue;
            }
            long amount = parse(entries.get(name));
            if (amount < 0) {
                warning.accept("Expected a nonnegative whole-dollar price at Credits.yml Prices." + name
                        + ". This skill is off sale.");
            } else if (amount > 0) {
                prices.put(skill, amount);
            }
        }
        return prices;
    }

    static long parse(Object value) {
        if (!(value instanceof Integer || value instanceof Long)) return -1;
        long price = ((Number) value).longValue();
        return price >= 0 && price <= 9007199254740991L ? price : -1;
    }

    static String format(long price) {
        return price <= 0 ? "" : String.format(Locale.US, "$%,d", price);
    }

    // No SQL queries during gameplay checks. Re-read on menu open and after a successful purchase.
    void load(Player player) {
        UUID id = player.getUniqueId();
        tasks.loadOwnership(db -> {
            Set<String> purchases = db.unlocked(id);
            return () -> {
                if (current(player)) remember(id, purchases);
            };
        });
    }

    void remember(UUID id, Set<String> purchases) { owned.put(id, purchases); }
    void forget(UUID id) { owned.remove(id); }

    boolean owns(UUID id, SkillType skill) {
        Set<String> purchases = owned.get(id);
        return purchases != null && purchases.contains(skill.name());
    }

    long price(Player player, SkillType skill) {
        if (skill.isChildSkill() || skill.isUnlocked(player)
                || !player.hasPermission("mcmmo.skills." + skill.name().toLowerCase(Locale.ROOT))) return 0;
        return prices.getOrDefault(skill, 0L);
    }

    private boolean current(Player player) {
        return player.isOnline() && plugin.getServer().getPlayer(player.getUniqueId()) == player;
    }

    private boolean eligible(Player player, SkillType skill, long quotedPrice) {
        return current(player) && UserManager.getPlayerIfLoaded(player) != null
                && quotedPrice > 0
                && price(player, skill) == quotedPrice;
    }

    // Completion runs on the server thread. A null balance keeps the menu's previous credit count.
    void buy(Player player, SkillType skill, long price, BooleanSupplier active, Consumer<Long> finished) {
        Runnable failed = () -> finished.accept(null);
        if (!active.getAsBoolean() || !eligible(player, skill, price) || !plugin.getEconomy().isAvailable()) {
            failed.run();
            return;
        }
        UUID id = player.getUniqueId();
        tasks.reserveUnlock(player, skill.name(), price, () -> {
            // The player may have closed the shop or gained access during the database reservation.
            if (!active.getAsBoolean() || !eligible(player, skill, price)) {
                finish(player, skill, price, Payment.UNAVAILABLE, finished);
                return;
            }
            Payment payment = plugin.getEconomy().chargeUnlock(player, price);
            if (payment == Payment.UNCERTAIN) {
                // Preserve the pending row. Repeating the withdrawal could double-charge the player.
                plugin.getLogger().severe("Review Vault payment for " + id + " " + skill.name()
                        + " " + format(price) + ". Purchase remains pending.");
                failed.run();
                return;
            }
            finish(player, skill, price, payment, finished);
        }, failed);
    }

    private void finish(Player player, SkillType skill, long price, Payment payment, Consumer<Long> finished) {
        UUID id = player.getUniqueId();
        boolean paid = payment == Payment.PAID;
        Runnable failed = () -> finished.accept(null);
        tasks.settle(player, db -> {
            Set<String> skills;
            try {
                db.finishUnlock(id, skill.name(), paid);
                skills = paid ? db.unlocked(id) : null;
            } catch (SQLException failure) {
                plugin.getLogger().log(Level.SEVERE, "Check skill purchase for " + id + " " + skill.name()
                        + " " + format(price) + ", payment confirmed=" + paid, failure);
                return failed;
            }
            Long balance = paid ? readBalance(db, id) : null;
            return () -> {
                // Publish the committed ownership before redrawing the skill, even after a reconnect.
                if (paid && plugin.getServer().getPlayer(id) != null) remember(id, skills);
                finished.accept(balance);
                if (payment == Payment.INSUFFICIENT && current(player)) {
                    String text = settings.message("InsufficientFunds", player.getName(), price)
                            .replace("%skill%", skill.getName()).replace("%price%", format(price));
                    if (!text.isEmpty()) player.sendMessage(text);
                }
            };
        }, failed);
    }

    private Long readBalance(CreditStore db, UUID id) {
        try {
            return db.balance(id);
        } catch (SQLException error) {
            plugin.getLogger().log(Level.WARNING, "Could not refresh the credit count for " + id, error);
            return null;
        }
    }
}
