package com.gmail.nossr50.credits;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.Test;

import static org.junit.Assert.*;

public class CreditsCommandTest {
    private List<String> replies(boolean admin, CreditSettings settings, String... args) {
        return replies(Player.class, admin, settings, args);
    }

    private List<String> replies(Class<? extends CommandSender> type, boolean admin, CreditSettings settings,
                                 String... args) {
        List<String> messages = new ArrayList<>();
        CommandSender sender = (CommandSender) Proxy.newProxyInstance(
                type.getClassLoader(), new Class<?>[] {type},
                (proxy, method, params) -> {
                    switch (method.getName()) {
                        case "getName": return "Alex";
                        case "isOp": return false;
                        case "hasPermission": return admin && "mcmmo.admin".equals(params[0]);
                        case "sendMessage": messages.add((String) params[0]); return null;
                        default: throw new AssertionError("Unexpected call: " + method.getName());
                    }
                });
        // These replies must not start an account lookup or a transaction.
        assertTrue(new CreditsCommand(settings, null).onCommand(sender, null, "credits", args));
        return messages;
    }

    private void expectReply(boolean admin, String expected, String... args) {
        assertEquals(Collections.singletonList(expected), replies(admin, null, args));
    }

    @Test public void paymentShowsUsageWithoutRequiringPermission() {
        String usage = "§cUSAGE: /credits pay <player> <amount>";
        expectReply(false, usage, "pay");
        expectReply(false, usage, "PaY");
        expectReply(false, usage, "pay", "Alex");
        expectReply(false, usage, "pay", "1");
        expectReply(false, usage, "pay", "", "1");
        expectReply(false, usage, "pay", "Alex", "");
        expectReply(false, usage, "pay", "Alex", "1", "extra");
    }

    @Test public void explicitSelfPaymentsUseCreditSelfEvenForInvalidAmounts() throws Exception {
        String yaml = "messages:\n  Prefix: '&d[Shop]'\n  CreditSelf: '&cNo self-payment for %player%'\n";
        CreditSettings settings = new CreditSettings(yaml, yaml);
        for (String amount : new String[] {"1", "500", "-q", "1x", "0", "-1", "2.5", "9223372036854775808"}) {
            assertEquals(amount, Collections.singletonList("§cNo self-payment for Alex"),
                    replies(false, settings, "PaY", "aLeX", amount));
        }
        assertEquals(Collections.singletonList("§cNo self-payment for Alex"), replies(true, settings, "pay", "Alex", "1"));
        CreditSettings muted = new CreditSettings("messages:\n  CreditSelf: ''\n", yaml);
        assertTrue(replies(false, muted, "pay", "Alex", "-q").isEmpty());
    }

    @Test public void staffAdjustingOwnCreditsStillGetAmountChecks() throws Exception {
        String yaml = "messages:\n  NumberInteger: 'Positive integer'\n  MustBeNumber: 'Digits only'\n";
        CreditSettings settings = new CreditSettings(yaml, yaml);
        for (String verb : new String[] {"give", "take"}) {
            assertEquals(Collections.singletonList("Digits only"), replies(true, settings, verb, "Alex", "-q"));
            assertEquals(Collections.singletonList("Positive integer"), replies(true, settings, verb, "Alex", "0"));
            expectReply(false, "§cInsufficient permissions", verb, "Alex", "-q");
        }
    }

    @Test public void unknownActionsShowOnlyAvailableSyntaxAndNeverTransfer() {
        String view = "§cUSAGE: /credits <player>";
        assertEquals(Arrays.asList(view, "§cUSAGE: /credits pay <player> <amount>"),
                replies(false, null, "Alex", "1"));
        assertEquals(Arrays.asList(view, "§cUSAGE: /credits <pay,give,take> <player> <amount>"),
                replies(true, null, "typo", "Alex", "1"));
        assertEquals(Arrays.asList(view, "§cUSAGE: /credits <give,take> <player> <amount>"),
                replies(ConsoleCommandSender.class, false, null, "typo", "Alex", "1"));
        assertEquals(Collections.singletonList("§cThat is an in-game only command"),
                replies(ConsoleCommandSender.class, false, null, "pay", "Alex", "1"));
    }

    @Test public void staffCommandsShowTheirOwnUsageToAdmins() {
        for (String verb : new String[] {"take", "give"}) {
            String usage = "§cUSAGE: /credits " + verb + " <player> <amount>";
            expectReply(true, usage, verb);
            expectReply(true, usage, verb.toUpperCase(java.util.Locale.ROOT));
            expectReply(true, usage, verb, "Alex");
        }
    }

    @Test public void staffCommandsStillRequirePermissionBeforeUsage() {
        for (String verb : new String[] {"give", "take"}) {
            expectReply(false, "§cInsufficient permissions", verb);
            expectReply(false, "§cInsufficient permissions", verb, "Alex");
        }
    }
}
