package com.gmail.nossr50.commands;

import com.gmail.nossr50.commands.hardcore.HardcoreCommand;
import com.gmail.nossr50.commands.hardcore.VampirismCommand;
import com.gmail.nossr50.commands.player.McrankCommand;
import com.gmail.nossr50.commands.party.PartySubcommandType;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.commands.CommandUtils;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.PluginDescriptionFile;
import org.junit.Test;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;

import static org.junit.Assert.*;

public class CommandDenialTest {
    private final List<String> messages = new ArrayList<>();
    private final Set<String> permissions = new HashSet<>();
    private final Set<String> deniedNodes = new HashSet<>();
    private final CommandSender sender = (CommandSender) Proxy.newProxyInstance(
            CommandSender.class.getClassLoader(), new Class<?>[] {CommandSender.class},
            (proxy, method, args) -> {
                switch (method.getName()) {
                    case "hasPermission": return permissions.contains(args[0]);
                    case "isPermissionSet": return permissions.contains(args[0]) || deniedNodes.contains(args[0]);
                    case "sendMessage": messages.add((String) args[0]); return null;
                    default: throw new AssertionError("Unexpected call before denial: " + method.getName());
                }
            });

    private void denied(CommandExecutor executor, String... args) {
        messages.clear();
        assertTrue("A denial must suppress usage output", executor.onCommand(sender, null, "", args));
        assertEquals(Collections.singletonList("§4Insufficient permissions."), messages);
    }

    @Test public void bareMcmmoIsSilentAndSuppressesBukkitUsage() {
        McmmoCommand command = new McmmoCommand();
        assertTrue(command.onCommand(sender, null, "mcmmo", new String[0]));
        assertTrue(messages.isEmpty());

        permissions.add(Permissions.PLAYER_COMMANDS);
        permissions.add("mcmmo.commands.mcmmo.description");
        permissions.add("mcmmo.showversion");
        assertTrue(command.onCommand(sender, null, "mcmmo", new String[0]));
        assertTrue(command.onCommand(sender, null, "mcmmo:mcmmo", new String[0]));
        assertTrue(messages.isEmpty());
    }

    @Test public void partialGrantsUseOneDenialWithoutShowingHelpOrLoadingTargets() {
        permissions.add("mcmmo.commands.mcmmo.description");
        permissions.add("mcmmo.commands.mcmmo.help");
        for (String alias : new String[] {"help", "?", "commands"}) {
            denied(new McmmoCommand(), alias);
            denied(new McmmoCommand(), alias, "2");
        }
        permissions.add("mcmmo.commands.mcrank");
        denied(new McrankCommand(), "AnotherPlayer");
        permissions.add("mcmmo.commands.mcability");
        denied(new McabilityCommand(), "AnotherPlayer");
    }

    @Test public void bukkitUsesTheSamePermissionForEveryRestrictedRoot() throws Exception {
        try (InputStream input = getClass().getResourceAsStream("/plugin.yml")) {
            PluginDescriptionFile description = new PluginDescriptionFile(input);
            for (String name : new String[] {"mctop", "mcrank", "inspect", "mccooldown", "mobhealth",
                    "mcscoreboard", "party", "partychat", "ptp"}) {
                assertEquals(name, Permissions.PLAYER_COMMANDS, description.getCommands().get(name).get("permission"));
            }
            for (String name : new String[] {"mcmmo", "mcstats", "mcnotify", "mcability"}) {
                assertNull(name, description.getCommands().get(name).get("permission"));
            }
        }
    }

    @Test public void onlyPurchasableSkillsHaveUnlockNodesAndNoneAreGrantedByDefault() throws Exception {
        Set<String> expected = new HashSet<>();
        for (String skill : new String[] {"acrobatics", "alchemy", "archery", "axes", "excavation",
                "fishing", "herbalism", "mining", "repair", "swords", "taming", "unarmed", "woodcutting"}) {
            expected.add("mcmmo.unlock." + skill);
        }
        Set<String> declared = new HashSet<>();
        try (InputStream input = getClass().getResourceAsStream("/plugin.yml")) {
            Map<?, ?> descriptor = (Map<?, ?>) new Yaml(new SafeConstructor()).load(input);
            Map<?, ?> nodes = (Map<?, ?>) descriptor.get("permissions");
            for (Map.Entry<?, ?> entry : nodes.entrySet()) {
                String name = (String) entry.getKey();
                Map<?, ?> node = (Map<?, ?>) entry.getValue();
                if (name.contains(".unlock.")) {
                    assertEquals(name, Boolean.FALSE, node.get("default"));
                    declared.add(name);
                }
                if (node.containsKey("children")) {
                    Map<?, ?> children = (Map<?, ?>) node.get("children");
                    assertTrue(name, Collections.disjoint(expected, children.keySet()));
                }
            }
        }
        assertEquals(expected, declared);
    }

    @Test public void formerSharedGrantAloneDoesNotAuthorizePlayerCommands() {
        permissions.add("mcmmo.commands.party");
        assertFalse(Permissions.party(sender));
        assertFalse(Permissions.partySubcommand(sender, PartySubcommandType.CREATE));
        assertFalse(Permissions.partyChat(sender));
        assertFalse(Permissions.partyTeleportSend(sender));
        assertFalse(Permissions.mcrank(sender));
        assertFalse(Permissions.inspect(sender));
        denied(new McmmoCommand(), "help");
    }

    @Test public void oneGrantWorksWithoutExpandingChildrenAndKeepsStaffChecks() {
        assertTrue(Permissions.mcmmoDescription(sender));
        assertTrue(Permissions.mcability(sender));
        permissions.add("mcmmo.chat.partychat");
        permissions.add("mcmmo.commands.ptp.send");
        assertFalse(Permissions.partyChat(sender));
        assertFalse(Permissions.partyTeleportSend(sender));
        permissions.clear();
        permissions.add("mcmmo.commands.player");
        assertTrue(Permissions.mcmmoHelp(sender));
        assertTrue(Permissions.mcrank(sender));
        assertTrue(Permissions.inspect(sender));
        assertTrue(Permissions.partyChat(sender));
        assertTrue(Permissions.partyTeleportSend(sender));
        assertTrue(Permissions.partySubcommand(sender, PartySubcommandType.CREATE));
        assertFalse(Permissions.mcrankOthers(sender));
        assertFalse(Permissions.inspectHidden(sender));
        assertFalse(Permissions.partyTeleportAllWorlds(sender));
        denied(new McabilityCommand(), "AnotherPlayer");
        deniedNodes.add("mcmmo.commands.party.create");
        deniedNodes.add("mcmmo.commands.ptp.send");
        assertFalse(Permissions.partySubcommand(sender, PartySubcommandType.CREATE));
        assertFalse(Permissions.partyTeleportSend(sender));
    }

    @Test public void toggleAndModifyGrantsAreIndependent() {
        permissions.add("mcmmo.commands.hardcore.toggle");
        permissions.add("mcmmo.commands.vampirism.modify");
        denied(new HardcoreCommand(), "5");
        denied(new VampirismCommand(), "off");
        denied(new VampirismCommand(), "mining", "on");
    }

    @Test public void offlineDenialDoesNotReadTheProfile() {
        assertTrue(CommandUtils.inspectOffline(sender, null, false));
        assertEquals(Collections.singletonList("§4Insufficient permissions."), messages);
    }
}
