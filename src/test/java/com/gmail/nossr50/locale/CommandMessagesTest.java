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
        assertEquals("§8[§3MCMMO§8] §aDone", style.display("Commands.AdminChat.On", "§8[§3MCMMO§8]  §aDone"));
        assertEquals("", style.display("Item.ChimaeraWing.Fail", " "));
        assertEquals("§aDone", new MessageStyle("").display("Commands.AdminChat.On", "§6[MCMMO] §aDone"));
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
        assertEquals("§cUse §f/mctop <skill> <page>", CommandMessages.formatUsage("§cUse §f%usage%",
                "/mctop", " <skill> ", "", null, "[page]"));
        assertEquals("/%name%", CommandMessages.formatUsage("%usage%", "%name%"));
        assertEquals("", CommandMessages.formatUsage(" ", "mctop"));
    }

    @Test public void onlySyntaxIsLowercaseAndChoicesUseTightCommas() {
        assertEquals("§cUSAGE: /give debuff <dffd,dff,df>", CommandMessages.usage(
                "/GiVe", "DeBuff", "[DFFD , dFf | DF]"));
        assertEquals("§cUSAGE: /mobhealth <disabled,hearts,bar>",
                CommandMessages.usage("mobhealth", LocaleLoader.getString("Commands.Usage.MobHealth")));
        assertEquals("§cUSAGE: /addxp <player> <skill> <xp>",
                CommandMessages.usage("ADDXP", "[PLAYER]", "<SKILL>", "<XP>"));
        assertEquals("§a[Help] /example <nuevo valor> <one,two>!",
                CommandMessages.formatUsage("§a[Help] %usage%!", "Example", "[Nuevo Valor]", "<ONE, TWO>"));
    }

    @Test public void localizedHelpKeepsDescriptionsAndDecorativeBrackets() {
        assertEquals("&3Guide for {0} - /{1} ? <seite>",
                CommandMessages.defaultSyntax("Guides.Available", "&3Guide for {0} - /{1} ? [Seite]"));
        assertEquals("&c---[]&aOTHER COMMANDS&c[]---",
                CommandMessages.defaultSyntax("Commands.Other", "&c---[]&aOTHER COMMANDS&c[]---"));
    }

    @Test public void previousUsageDefaultsUpgradeOnceAndRetainCustomMessages() throws Exception {
        Path file = files.newFile("lang.yml").toPath();
        String old = HEADER.replace("format 3", "format 7")
                + "MCMMO:\n  IncorrectUsage: '&cIncorrect Usage: &f%usage%'\n  NoPermission: '&aCustom'\n"
                + "Commands:\n  Usage:\n    Optional: '[{0}]'\n    MobHealth: '<DISABLED | HEARTS | BAR>'\n"
                + "    Player: 'Target'\n  Help:\n    Reset: '&3 /skillreset <skill|all> {0}'\n";
        Files.write(file, old.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog migrated = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§cUSAGE: %usage%", migrated.display("MCMMO.IncorrectUsage"));
        assertEquals("§aCustom", migrated.display("MCMMO.NoPermission"));
        assertEquals("<{0}>", migrated.text("Commands.Usage.Optional"));
        assertEquals("<disabled,hearts,bar>", migrated.text("Commands.Usage.MobHealth"));
        assertEquals("Target", migrated.text("Commands.Usage.Player"));
        assertEquals("§3 /skillreset <skill,all> {0}", migrated.text("Commands.Help.Reset"));
        byte[] upgraded = Files.readAllBytes(file);
        assertEquals(8, LanguageFile.generatedFormat(new String(upgraded, StandardCharsets.UTF_8)));
        new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertArrayEquals(upgraded, Files.readAllBytes(file));
        assertTrue(warnings.toString(), warnings.isEmpty());
    }

    @Test public void customizedAndSilentUsageTemplatesSurviveAnUpgrade() throws Exception {
        for (String value : new String[] {"", "Try %usage%"}) {
            Path file = files.newFile().toPath();
            String old = HEADER.replace("format 3", "format 7") + "MCMMO:\n  IncorrectUsage: '" + value + "'\n";
            Files.write(file, old.getBytes(StandardCharsets.UTF_8));
            LanguageCatalog migrated = new LanguageCatalog(Locale.US, null, file, warnings::add);
            assertEquals(value, migrated.display("MCMMO.IncorrectUsage"));
            assertEquals(value, new LanguageCatalog(Locale.US, null, file, warnings::add).display("MCMMO.IncorrectUsage"));
        }
        assertTrue(warnings.toString(), warnings.isEmpty());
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
