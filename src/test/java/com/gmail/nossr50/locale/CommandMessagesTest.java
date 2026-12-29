package com.gmail.nossr50.locale;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class CommandMessagesTest {
    private static final String HEADER = "# MCMMO | lang.yml | format 3\n# Generated from locale en_US\n";
    @Rule public TemporaryFolder files = new TemporaryFolder();
    private final List<String> warnings = new ArrayList<>();

    @Test public void prefixUsesOneSpaceAndPreservesExplicitColors() {
        MessageStyle style = new MessageStyle("  §8[§3MCMMO§8]  ");
        assertEquals("§8[§3MCMMO§8] §cWait", style.display("Item.Generic.Wait", "§6[MCMMO]  §cWait"));
        assertEquals("§8[§3MCMMO§8] §fSuccess", style.display("Repair.Arcane.Perfect", " Success "));
        assertEquals("§8[§3MCMMO§8] §aDone", style.display("Commands.Notifications.On", "§8[§3MCMMO§8]  §aDone"));
        assertEquals("", style.display("Item.ChimaeraWing.Fail", " "));
        assertEquals("§aDone", new MessageStyle("").display("Commands.Notifications.On", "§6[MCMMO] §aDone"));
    }

    @Test public void commandExceptionsAndLabelsKeepExactText() {
        MessageStyle style = new MessageStyle("§b[My Server]");
        for (String key : new String[] {"MCMMO.NoPermission", "MCMMO.InGameOnly", "MCMMO.IncorrectUsage",
                "MCMMO.PlayerNotFound", "MCMMO.NoSkillNote", "MOTD.Version", "Commands.Help.Skill",
                "Commands.Stats.Self", "Scoreboard.Header.PowerLevel", "Chat.AdminPrefix", "Repair.Arcane.Rank",
                "Repair.Arcane.Chance.Downgrade", "Item.ChimaeraWing.Name", "Item.ChimaeraWing.Lore"}) {
            assertEquals(key, " §cText ", style.display(key, " §cText "));
        }
    }

    @Test public void usageSubstitutesLiteralSyntaxExactlyOnce() {
        assertEquals("§cUse §f/mctop <skill> [page]", CommandMessages.formatUsage("§cUse §f%usage%",
                "/mctop", " <skill> ", "", null, "[page]"));
        assertEquals("/%name%", CommandMessages.formatUsage("%usage%", "%name%"));
        assertEquals("", CommandMessages.formatUsage(" ", "mctop"));
    }

    @Test public void customSharedValuesWinAndOldUsageIsMigrated() throws Exception {
        Path file = files.newFile("lang.yml").toPath();
        Files.write(file, (HEADER + "MCMMO:\n  PlayerNotFound: '&cNo match'\n"
                + "Commands:\n  NoConsole: 'Players only'\n  DoesNotExist: 'Missing'\n"
                + "  Offline: 'Away'\n  NotLoaded: 'Wait'\n  Usage.1: 'Use /{0} {1}'\n").getBytes(StandardCharsets.UTF_8));
        LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertEquals("§cNo match", catalog.display("MCMMO.PlayerNotFound"));
        assertEquals("Players only", catalog.display("MCMMO.InGameOnly"));
        assertEquals("Use %usage%", catalog.display("MCMMO.IncorrectUsage"));
        assertNull(catalog.display("Commands.NotLoaded"));
        assertFalse(new String(Files.readAllBytes(file), StandardCharsets.UTF_8).contains("Offline: 'Away'"));
    }

    @Test public void malformedLegacyMessageKeepsOriginalFileAndUsesFallback() throws Exception {
        Path file = files.newFile("lang.yml").toPath();
        byte[] original = (HEADER + "Commands:\n  DoesNotExist: 'Broken {3}'\n").getBytes(StandardCharsets.UTF_8);
        Files.write(file, original);
        LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§c§l[!] §cPlayer not found", catalog.display("MCMMO.PlayerNotFound"));
        assertTrue(warnings.toString(), warnings.stream().anyMatch(w -> w.contains("MCMMO.PlayerNotFound")));
        assertArrayEquals(original, Files.readAllBytes(file));
    }
}
