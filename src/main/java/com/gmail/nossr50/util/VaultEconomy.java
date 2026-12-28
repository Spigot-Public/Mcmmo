package com.gmail.nossr50.util;

import java.util.OptionalDouble;
import java.util.function.Function;
import java.util.logging.Level;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.RegisteredServiceProvider;

/** Read-only personal economy access. Use on the server thread. Never creates accounts. */
public final class VaultEconomy {
    public enum Funds { AVAILABLE, INSUFFICIENT, NO_ACCOUNT, UNAVAILABLE }

    private final Plugin owner;
    private boolean warned;

    public VaultEconomy(Plugin owner) {
        this.owner = owner;
    }

    public boolean isAvailable() {
        return query(provider -> true, false);
    }

    /** An unavailable account or service is different from a balance of zero. */
    public OptionalDouble balance(OfflinePlayer player) {
        if (player == null) return OptionalDouble.empty();
        return query(provider -> provider.balance(player), OptionalDouble.empty());
    }

    public Funds checkFunds(OfflinePlayer player, double amount) {
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("The amount must be finite and nonnegative.");
        }
        if (player == null) return Funds.NO_ACCOUNT;
        return query(provider -> provider.checkFunds(player, amount), Funds.UNAVAILABLE);
    }

    public void logConnection() {
        String name = query(Provider::name, null);
        if (name != null) {
            owner.getLogger().info("Vault economy connected to " + name + ".");
        }
    }

    // Do not retain a provider across registrations, priority changes or plugin shutdown.
    private <T> T query(Function<Provider, T> action, T unavailable) {
        if (!owner.isEnabled() || !owner.getServer().isPrimaryThread()
                || !owner.getServer().getPluginManager().isPluginEnabled("Vault")) {
            return unavailable;
        }
        try {
            Provider provider = Provider.current(owner);
            if (provider == null) return unavailable;
            T answer = action.apply(provider);
            warned = false;
            return answer;
        } catch (RuntimeException | LinkageError ex) {
            if (!warned) {
                warned = true;
                owner.getLogger().log(Level.WARNING, "Vault economy lookup failed. Skill progression is unaffected.", ex);
            }
            return unavailable;
        }
    }

    /** Isolate Vault types so the rest of mcMMO can load without Vault installed. */
    private static final class Provider {
        private final Economy economy;

        static Provider current(Plugin owner) {
            RegisteredServiceProvider<Economy> registration =
                    owner.getServer().getServicesManager().getRegistration(Economy.class);
            if (registration == null || !registration.getPlugin().isEnabled()) return null;
            Economy economy = registration.getProvider();
            return economy != null && economy.isEnabled() ? new Provider(economy) : null;
        }

        private Provider(Economy economy) {
            this.economy = economy;
        }

        String name() {
            return economy.getName();
        }

        OptionalDouble balance(OfflinePlayer player) {
            if (!economy.hasAccount(player)) return OptionalDouble.empty();
            double value = economy.getBalance(player);
            return Double.isFinite(value) ? OptionalDouble.of(value) : OptionalDouble.empty();
        }

        Funds checkFunds(OfflinePlayer player, double amount) {
            if (!economy.hasAccount(player)) return Funds.NO_ACCOUNT;
            return economy.has(player, amount) ? Funds.AVAILABLE : Funds.INSUFFICIENT;
        }
    }
}
