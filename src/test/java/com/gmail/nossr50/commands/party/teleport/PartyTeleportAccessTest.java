package com.gmail.nossr50.commands.party.teleport;

import java.lang.reflect.Proxy;

import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.Test;

import static org.junit.Assert.*;

public class PartyTeleportAccessTest {
    private static <T> T stub(Class<T> type, java.util.function.Function<String, Object> response) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] { type },
                (proxy, method, args) -> response.apply(method.getName())));
    }

    private static Object unexpected(String method) {
        throw new AssertionError("Unexpected call to " + method);
    }

    @Test public void noPartyCompletionsForConsoleOrUnloadedPlayers() {
        CommandSender console = stub(CommandSender.class, PartyTeleportAccessTest::unexpected);
        Player joining = stub(Player.class, method -> {
            if (method.equals("hasPermission")) return true;
            if (method.equals("hasMetadata")) return false;
            return unexpected(method);
        });
        assertTrue(PtpCommand.completeArgument(console, "z").isEmpty());
        assertTrue(PtpCommand.completeArgument(joining, "z").isEmpty());
    }

    @Test public void operatorHostSkipsOnlyTheClaimCheck() {
        Player host = stub(Player.class, method -> method.equals("isOp") ? true : unexpected(method));
        assertTrue(FactionTeleport.allows(host, stub(Player.class, PartyTeleportAccessTest::unexpected)));
    }

    @Test public void serverWithoutFactionsRetainsPartyTeleports() {
        PluginManager plugins = stub(PluginManager.class, method -> method.equals("getPlugin") ? null : unexpected(method));
        Server server = stub(Server.class, method -> method.equals("getPluginManager") ? plugins : unexpected(method));
        Player host = stub(Player.class, method -> {
            if (method.equals("isOp")) return false;
            if (method.equals("getServer")) return server;
            return unexpected(method);
        });
        assertTrue(FactionTeleport.allows(host, stub(Player.class, PartyTeleportAccessTest::unexpected)));
    }
}
