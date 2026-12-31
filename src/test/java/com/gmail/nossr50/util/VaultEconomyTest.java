package com.gmail.nossr50.util;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.logging.Level;
import java.util.logging.Logger;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.ServicesManager;
import org.junit.Test;

import static org.junit.Assert.*;

public class VaultEconomyTest {
    private boolean enabled = true, mainThread = true, vault = true, registered = true, active = true;
    private boolean account = true, fail;
    private double amount = 100;
    private int requests, accountReads, withdrawals;
    private boolean throwAfterWithdrawal;
    private EconomyResponse payment;
    private RegisteredServiceProvider<Economy> binding;
    private final Logger logger = Logger.getAnonymousLogger();
    private final OfflinePlayer player = stub(OfflinePlayer.class, (p, method, args) -> {
        throw new AssertionError("Unexpected player lookup " + method);
    });
    private final PluginManager manager = stub(PluginManager.class, (p, method, args) -> {
        assertEquals("isPluginEnabled", method.getName());
        assertEquals("Vault", args[0]);
        return vault;
    });
    private final ServicesManager services = stub(ServicesManager.class, (p, method, args) -> {
        assertEquals("getRegistration", method.getName());
        assertSame(Economy.class, args[0]);
        requests++;
        return binding;
    });
    private final Server server = stub(Server.class, (p, method, args) -> {
        switch (method.getName()) {
            case "getPluginManager": return manager;
            case "getServicesManager": return services;
            case "isPrimaryThread": return mainThread;
            default: throw new AssertionError(method);
        }
    });
    private final Plugin owner = stub(Plugin.class, (p, method, args) -> {
        switch (method.getName()) {
            case "isEnabled": return enabled;
            case "getServer": return server;
            case "getLogger": return logger;
            default: throw new AssertionError(method);
        }
    });
    private final VaultEconomy hook = new VaultEconomy(owner);

    private static <T> T stub(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler));
    }

    private void register(double initial) {
        double value = initial;
        Plugin plugin = stub(Plugin.class, (p, method, args) -> {
            assertEquals("isEnabled", method.getName());
            return registered;
        });
        Economy service = stub(Economy.class, (p, method, args) -> {
            if (method.getName().equals("isEnabled")) return active;
            if (method.getName().equals("getName")) return "Test economy";
            assertSame(player, args[0]);
            if (method.getName().equals("hasAccount")) return account;
            assertTrue("No provider reads for missing accounts", account);
            accountReads++;
            if (fail) throw new IllegalStateException("provider restarting");
            switch (method.getName()) {
                case "withdrawPlayer":
                    withdrawals++;
                    assertEquals(25000D, (double) args[1], 0.0);
                    if (throwAfterWithdrawal) throw new IllegalStateException("provider disconnected");
                    return payment;
                case "getBalance": return value;
                case "has": return amount >= (double) args[1];
                default: throw new AssertionError("Unexpected transaction or account mutation " + method);
            }
        });
        binding = new RegisteredServiceProvider<>(Economy.class, service, ServicePriority.Normal, plugin);
        logger.setLevel(Level.OFF);
    }

    @Test public void unlocksRequireAnAvailableAccountWithFundsAndAnExactWithdrawal() {
        register(25000.75);
        assertEquals(VaultEconomy.Payment.INSUFFICIENT, hook.chargeUnlock(player, 25000));
        amount = 25000.75;
        account = false;
        assertEquals(VaultEconomy.Payment.UNAVAILABLE, hook.chargeUnlock(player, 25000));
        account = true;
        mainThread = false;
        assertEquals(VaultEconomy.Payment.UNAVAILABLE, hook.chargeUnlock(player, 25000));
        mainThread = true;
        assertEquals(VaultEconomy.Payment.UNAVAILABLE, hook.chargeUnlock(player, 0));
        assertEquals(VaultEconomy.Payment.UNAVAILABLE, hook.chargeUnlock(player, Long.MAX_VALUE));
        assertEquals(0, withdrawals);
        payment = new EconomyResponse(25000, 0.75, EconomyResponse.ResponseType.SUCCESS, null);
        assertEquals(VaultEconomy.Payment.PAID, hook.chargeUnlock(player, 25000));
        assertEquals(1, withdrawals);
    }

    @Test public void creditLinesAndNonFiniteBalancesCannotFundAOneClickUnlock() {
        // The provider approves has(), even on overdraft. Enforce the player's actual balance.
        amount = 50000;
        register(24999.99);
        assertEquals(VaultEconomy.Payment.INSUFFICIENT, hook.chargeUnlock(player, 25000));
        register(Double.NaN);
        assertEquals(VaultEconomy.Payment.UNAVAILABLE, hook.chargeUnlock(player, 25000));
        register(Double.POSITIVE_INFINITY);
        assertEquals(VaultEconomy.Payment.UNAVAILABLE, hook.chargeUnlock(player, 25000));
        assertEquals(0, withdrawals);
        register(25000);
        payment = new EconomyResponse(25000, 0, EconomyResponse.ResponseType.SUCCESS, null);
        assertEquals(VaultEconomy.Payment.PAID, hook.chargeUnlock(player, 25000));
        assertEquals(1, withdrawals);
    }

    @Test public void failedPaymentsReportingMoneyMovedRequireReview() {
        register(40000);
        amount = 40000;
        payment = new EconomyResponse(0, 40000, EconomyResponse.ResponseType.FAILURE, "refused");
        assertEquals(VaultEconomy.Payment.UNAVAILABLE, hook.chargeUnlock(player, 25000));
        payment = new EconomyResponse(25000, 15000, EconomyResponse.ResponseType.FAILURE, "uncertain");
        assertEquals(VaultEconomy.Payment.UNCERTAIN, hook.chargeUnlock(player, 25000));
        assertEquals(2, withdrawals);
    }

    @Test public void ambiguousOrPartialVaultPaymentsAreNeverRetried() {
        register(55000);
        amount = 55000;
        assertEquals(VaultEconomy.Payment.UNCERTAIN, hook.chargeUnlock(player, 25000));
        assertEquals(1, withdrawals);
        payment = new EconomyResponse(10000, 45000, EconomyResponse.ResponseType.SUCCESS, null);
        assertEquals(VaultEconomy.Payment.UNCERTAIN, hook.chargeUnlock(player, 25000));
        assertEquals(2, withdrawals);
        throwAfterWithdrawal = true;
        assertEquals(VaultEconomy.Payment.UNCERTAIN, hook.chargeUnlock(player, 25000));
        assertEquals(3, withdrawals);
    }

    @Test public void connectionAndFailureDiagnosticsGoStraightToTheConsole() {
        register(10);
        java.util.List<java.util.logging.LogRecord> output = new java.util.ArrayList<>();
        logger.setUseParentHandlers(false);
        logger.setLevel(Level.ALL);
        logger.setFilter(record -> { output.add(record); return false; });
        hook.logConnection();
        fail = true;
        assertFalse(hook.balance(player).isPresent());
        assertFalse(hook.balance(player).isPresent());
        assertEquals(2, output.size());
        assertEquals(Level.INFO, output.get(0).getLevel());
        assertEquals("Vault economy connected to Test economy.", output.get(0).getMessage());
        assertEquals(Level.WARNING, output.get(1).getLevel());
        assertEquals("Vault economy lookup failed. Skill progression is unaffected.", output.get(1).getMessage());
        assertTrue(output.get(1).getThrown() instanceof IllegalStateException);
        fail = false;
        assertTrue(hook.balance(player).isPresent());
        fail = true;
        assertFalse(hook.balance(player).isPresent());
        assertEquals(3, output.size());
    }

    @Test public void resolvesLateEnableReplacementAndRemovalOnDemand() {
        assertFalse(hook.isAvailable());
        register(10);
        registered = false;
        assertFalse(hook.isAvailable());
        registered = true;
        active = false;
        assertFalse(hook.isAvailable());
        active = true;
        assertTrue(hook.isAvailable());
        hook.logConnection();
        assertEquals(0, accountReads);
        assertEquals(10, hook.balance(player).getAsDouble(), 0);
        register(20);
        assertEquals(20, hook.balance(player).getAsDouble(), 0);
        binding = null;
        assertEquals(VaultEconomy.Funds.UNAVAILABLE, hook.checkFunds(player, 5));
        assertFalse(hook.balance(player).isPresent());
    }

    @Test public void neverRequestsServiceOffThreadOrWhileDisabled() {
        register(40);
        vault = false;
        assertFalse(hook.isAvailable());
        vault = true;
        mainThread = false;
        assertFalse(hook.balance(player).isPresent());
        mainThread = true;
        enabled = false;
        assertEquals(VaultEconomy.Funds.UNAVAILABLE, hook.checkFunds(player, 1));
        assertEquals(0, requests);
    }

    @Test public void missingAccountsAreNotCreatedOrMistakenForZero() {
        register(0);
        account = false;
        assertFalse(hook.balance(player).isPresent());
        assertEquals(VaultEconomy.Funds.NO_ACCOUNT, hook.checkFunds(player, 5));
        assertEquals(0, accountReads);
        account = true;
        assertEquals(0, hook.balance(player).getAsDouble(), 0);
    }

    @Test public void usesProviderComparisonEvenWhenDisplayedBalanceIsRoundedDown() {
        register(Math.nextDown(100.0));
        assertEquals(VaultEconomy.Funds.AVAILABLE, hook.checkFunds(player, 100));
        assertEquals(VaultEconomy.Funds.INSUFFICIENT, hook.checkFunds(player, 100.01));
        assertEquals(2, accountReads);
    }

    @Test public void providerFailureIsIsolatedAndRecovers() {
        register(20);
        fail = true;
        assertFalse(hook.balance(player).isPresent());
        assertEquals(VaultEconomy.Funds.UNAVAILABLE, hook.checkFunds(player, 1));
        fail = false;
        assertEquals(20, hook.balance(player).getAsDouble(), 0);
        register(Double.NaN);
        assertFalse(hook.balance(player).isPresent());
    }

    @Test public void invalidAmountsNeverReachVault() {
        register(20);
        for (double amount : new double[]{-0.01, Double.NaN, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY}) {
            try {
                hook.checkFunds(player, amount);
                fail("Invalid amount accepted");
            } catch (IllegalArgumentException expected) {
                assertEquals(0, requests);
            }
        }
    }
}
