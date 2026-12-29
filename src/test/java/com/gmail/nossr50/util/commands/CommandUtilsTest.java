package com.gmail.nossr50.util.commands;

import com.gmail.nossr50.datatypes.player.PlayerProfile;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.OfflinePlayer;
import org.junit.Test;

import static org.junit.Assert.*;

public class CommandUtilsTest {
    private static OfflinePlayer profile(String name) {
        return (OfflinePlayer) Proxy.newProxyInstance(OfflinePlayer.class.getClassLoader(),
                new Class<?>[] {OfflinePlayer.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getName")) return name;
                    throw new AssertionError("Unexpected player lookup: " + method);
                });
    }

    @Test public void nullNamesAreIgnoredAndExactMatchWinsEvenAfterAmbiguity() {
        OfflinePlayer[] players = {profile(null), profile("BigRed"), profile("RedFox"), profile("Red")};
        assertEquals("Red", CommandUtils.matchPlayer("red", players));
        assertEquals("rE", CommandUtils.matchPlayer("rE", players));
        assertEquals("RedFox", CommandUtils.matchPlayer("fox", players));
        assertEquals("Unknown", CommandUtils.matchPlayer("Unknown", players));
    }

    @Test public void mutationsTargetTheExactOfflineAccountAndCannotBypassVanish() {
        List<String> messages = new ArrayList<>();
        Player staff = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("canSee")) return false;
                    if (method.getName().equals("sendMessage")) { messages.add((String) args[0]); return null; }
                    throw new AssertionError(method);
                });
        Player alexander = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[] {Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getName")) return "Alexander";
                    throw new AssertionError(method);
                });
        Server server = (Server) Proxy.newProxyInstance(Server.class.getClassLoader(), new Class<?>[] {Server.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getPlayerExact")) return "Alexander".equals(args[0]) ? alexander : null;
                    throw new AssertionError("An edit must not use a prefix search: " + method);
                });
        PlayerProfile alex = new PlayerProfile("Alex", null, Collections.emptyMap(), Collections.emptyMap(),
                Collections.emptyMap(), null, 0);
        CommandTarget target = CommandTarget.forMutation(staff, "aLeX", server, name -> {
            assertEquals("aLeX", name);
            return alex;
        });
        assertSame(alex, target.profile());
        assertNull(target.online());
        assertTrue(messages.isEmpty());
        assertNull(CommandTarget.forMutation(staff, "Alexander", server, name -> {
            throw new AssertionError("A vanished player must not be edited offline");
        }));
        assertNull(CommandTarget.forMutation(staff, "Al", server, name -> alex));
        assertEquals(Collections.nCopies(2, "§c§l[!] §cPlayer not found"), messages);
    }

    @Test public void blankUsagesDoNotIntroduceEmptyChatLines() {
        assertEquals("", CommandRegistrationManager.joinUsages("", "", ""));
        assertEquals("/mcstats", CommandRegistrationManager.joinUsages("", "/mcstats", ""));
        assertEquals("/mcmmo\n/mcmmo help",
                CommandRegistrationManager.joinUsages("/mcmmo", "/mcmmo help"));
    }
}
