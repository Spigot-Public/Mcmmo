package com.gmail.nossr50.credits;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.junit.Test;

import static org.junit.Assert.*;

public class CreditsCommandTest {
    private void expectReply(boolean admin, String expected, String... args) {
        List<String> messages = new ArrayList<>();
        CommandSender sender = (CommandSender) Proxy.newProxyInstance(
                CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class},
                (proxy, method, params) -> {
                    switch (method.getName()) {
                        case "isOp": return false;
                        case "hasPermission": return admin && "mcmmo.admin".equals(params[0]);
                        case "sendMessage": messages.add((String) params[0]); return null;
                        default: throw new AssertionError("Unexpected call: " + method.getName());
                    }
                });
        // Incomplete commands must return before touching profiles or the credit store.
        assertTrue(new CreditsCommand(null, null).onCommand(sender, null, "credits", args));
        assertEquals(Collections.singletonList(expected), messages);
    }

    @Test public void paymentShowsUsageWithoutRequiringPermission() {
        String usage = "§cUSAGE: /credits pay <player> <amount>";
        expectReply(false, usage, "pay");
        expectReply(false, usage, "PaY");
        expectReply(false, usage, "pay", "Alex");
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
