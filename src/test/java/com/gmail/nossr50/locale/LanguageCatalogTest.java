package com.gmail.nossr50.locale;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.yaml.snakeyaml.error.YAMLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;

import static org.junit.Assert.*;

public class LanguageCatalogTest {
    @Rule public TemporaryFolder dir = new TemporaryFolder();
    private final List<String> warnings = new ArrayList<>();

    private static Map<String, String> english() {
        return LanguageCatalog.defaults(ResourceBundle.getBundle("com.gmail.nossr50.locale.locale", Locale.US));
    }

    @Test public void everyEnglishEntrySurvivesYaml() {
        Map<String,String> messages = english();
        assertTrue(messages.size() > 900);
        assertTrue(messages.containsKey("Commands.Stats"));
        assertTrue(messages.containsKey("Commands.Stats.Self"));
        String yaml = LanguageFile.render(messages, "en_US");
        assertEquals(messages, LanguageFile.parse(yaml, warnings::add));
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertTrue(yaml.contains("NoPermission: \"&4Insufficient permissions.\""));
        assertEquals(17, messages.get("mcMMO.Description").split("\n").length);
    }

    @Test public void publishedEnglishExampleMatchesFreshInstall() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        try (java.io.InputStream stream = getClass().getResourceAsStream("/config.yml")) {
            assertNotNull(stream);
            config.load(new java.io.InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        Path file = dir.getRoot().toPath().resolve("lang.yml");
        new LanguageCatalog(Locale.US, config, file, warnings::add);
        assertTrue(warnings.toString(), warnings.isEmpty());
        String published = new String(Files.readAllBytes(Paths.get("docs", "lang.yml")), StandardCharsets.UTF_8);
        String generated = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        assertEquals(published.replace("\r\n", "\n"), generated.replace("\r\n", "\n"));
    }

    @Test public void retiredAnniversaryMessagesAreOmittedAndExistingFilesArePreserved() throws Exception {
        Map<String, String> messages = english();
        assertFalse(LanguageFile.render(messages, "en_US").contains("Holiday:"));
        assertNull(LanguageCatalog.class.getResource("locale_extra_holiday.properties"));
        String fallback = messages.remove("Commands.mcconvert.Failed");
        assertNotNull(fallback);
        messages.put("Holiday.Anniversary.Greeting", "&aOld greeting");
        messages.put("mcMMO.NoPermission", "&cCustom denial");
        Path file = dir.newFile().toPath();
        byte[] original = LanguageFile.render(messages, "en_US").getBytes(StandardCharsets.UTF_8);
        Files.write(file, original);

        LanguageCatalog upgraded = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertNull(upgraded.text("Holiday.Anniversary.Greeting"));
        assertEquals(upgraded.original("Commands.mcconvert.Failed"), upgraded.text("Commands.mcconvert.Failed"));
        assertEquals("§cCustom denial", upgraded.text("mcMMO.NoPermission"));
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertArrayEquals(original, Files.readAllBytes(file));
    }

    @Test public void oldGeneratedFilesIgnoreRetiredSectionsWithoutRewriting() throws Exception {
        byte[] old = ("# mcMMO | lang.yml\r\n# Generated from locale en_US\r\n"
                + "Chat:\n  PartyPrefix: '[P]'\n  AllyPrefix: '[A]'\n  AdminPrefix: '&cStaff'\n"
                + "Commands:\n  Party:\n    Header: 'Old'\n  ptp:\n    Enabled: 'Old'\n"
                + "Party:\n  LevelUp: 'Old'\nmcMMO:\n  NoInvites: 'Old'\n").getBytes(StandardCharsets.UTF_8);
        Path file = dir.newFile().toPath();
        Files.write(file, old);
        LanguageCatalog upgraded = new LanguageCatalog(Locale.US, null, file, warnings::add);
        for (String key : Arrays.asList("Chat.PartyPrefix", "Chat.AllyPrefix", "Commands.Party.Header",
                "Commands.ptp.Enabled", "Party.LevelUp", "mcMMO.NoInvites")) {
            assertNull(key, upgraded.text(key));
        }
        assertEquals("§cStaff", upgraded.text("Chat.AdminPrefix"));
        assertNotNull(upgraded.text("Commands.mcconvert.Failed"));
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertArrayEquals(old, Files.readAllBytes(file));
    }

    @Test public void currentCatalogStillWarnsAboutMisspelledKeys() throws Exception {
        Path file = dir.newFile().toPath();
        String yaml = LanguageFile.render(english(), "en_US").replace("NoPermission:", "NoPermision:");
        Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§4Insufficient permissions.", catalog.text("mcMMO.NoPermission"));
        assertEquals(warnings.toString(), 1, warnings.size());
        assertTrue(warnings.get(0).contains("mcMMO.NoPermision"));
    }

    @Test public void firstBootImportsExistingEditsAndNeverOverwrites() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("Head_Rewards.Messages.Invalid", "&eAlready redeemed!");
        config.set("Head_Rewards.Lore", Arrays.asList("&aTest", "", "%credits% for %victim%"));
        config.set("Commands.partychat.Chat_Prefix_Format", "[[RED]]{0} >");
        config.set("Commands.adminchat.Chat_Prefix_Format", "[[GOLD]]{0} >");
        Path file = dir.getRoot().toPath().resolve("nested/lang.yml");
        LanguageCatalog first = new LanguageCatalog(Locale.US, config, file, warnings::add);
        assertEquals("§eAlready redeemed!", first.text("Head_Rewards.Messages.Invalid"));
        assertEquals("§aTest\n\n%credits% for %victim%", first.text("Head_Rewards.Lore"));
        assertNull(first.text("Chat.PartyPrefix"));
        assertEquals("§6{0} >", first.text("Chat.AdminPrefix"));
        String yaml = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        byte[] custom = yaml.replace("Already redeemed!", "Edited 中文").getBytes(StandardCharsets.UTF_8);
        Files.write(file, custom);
        LanguageCatalog next = new LanguageCatalog(Locale.US, config, file, warnings::add);
        assertEquals("§eEdited 中文", next.text("Head_Rewards.Messages.Invalid"));
        assertArrayEquals(custom, Files.readAllBytes(file));
        assertTrue(warnings.toString(), warnings.isEmpty());
    }

    @Test public void partialOverrideListsAndMalformedArguments() throws Exception {
        Path file = dir.newFile().toPath();
        String yaml = "mcMMO:\n  Description:\n    - \"&cOne, two\"\n    - \"O'Brien\"\n"
                + "  NoPermission: '&cPermission denied'\nMOTD:\n  Version: 'Bad {4}'\n"
                + "  PerksPrefix: 42\nScoreboard:\n  Header.PowerLevel: ''\n";
        Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog custom = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§cOne, two\nO'Brien", custom.text("mcMMO.Description"));
        assertEquals("§cPermission denied", custom.text("mcMMO.NoPermission"));
        for (String key : Arrays.asList("MOTD.Version", "MOTD.PerksPrefix", "Scoreboard.Header.PowerLevel", "Commands.Stats"))
            assertEquals(key, custom.original(key), custom.text(key));
        assertEquals(warnings.toString(), 3, warnings.size());
        assertArrayEquals(yaml.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(file));
    }

    @Test public void rejectInvalidWithoutTouchingIt() throws Exception {
        Path file = dir.newFile().toPath();
        for (String invalid : Arrays.asList("", "mcMMO: [", "mcMMO:\n  NoPermission: 'a'\n  NoPermission: 'b'",
                "mcMMO: &a\n  x: *a", "!!java.lang.Runtime {}")) {
            byte[] bytes = invalid.getBytes(StandardCharsets.UTF_8);
            Files.write(file, bytes);
            warnings.clear();
            LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
            assertEquals("§4Insufficient permissions.", catalog.text("mcMMO.NoPermission"));
            assertFalse(warnings.isEmpty());
            assertArrayEquals(bytes, Files.readAllBytes(file));
        }
    }

    @Test public void roundTripEscapesBlankLinesAndSymbols() {
        Map<String,String> data = new LinkedHashMap<>();
        data.put("Test.One", " leading and trailing   ");
        data.put("Test.Two", "# : \t \\ \" \nnext\n\n");
        data.put("Test.Off", "yes");
        data.put("Test.45", "&eHello, 漢字 ❤");
        data.put("Head_Rewards.Lore", "");
        assertEquals(data, LanguageFile.parse(LanguageFile.render(data, "en_US"), warnings::add));
        assertTrue(warnings.isEmpty());
    }

    @Test public void changingLocaleKeepsOnlyEdits() throws Exception {
        Path file = dir.newFile().toPath();
        String yaml = LanguageFile.render(english(), "en_US").replace("&4Insufficient permissions.", "&cMine!");
        Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog translated = new LanguageCatalog(Locale.GERMAN, null, file, warnings::add);
        assertEquals("§cMine!", translated.text("mcMMO.NoPermission"));
        assertEquals(translated.original("MOTD.Version"), translated.text("MOTD.Version"));
        assertEquals(Locale.GERMAN, translated.locale);
        assertTrue(warnings.toString(), warnings.isEmpty());
    }

    @Test public void colorAndArgumentIsolation() {
        assertEquals("§cIt's §a&cSteve", LocaleLoader.formatString("&cIt's [[GREEN]]{0}", "&cSteve"));
        assertEquals("§cA §cB", LocaleLoader.formatString("[[RED]]A &cB"));
        assertEquals("§lX§r", LocaleLoader.formatString("&lX[[RESET]]"));
        assertEquals("1,234", LocaleLoader.formatString("{0}", 1234));
        assertEquals("1.0.0", LocaleLoader.formatString("{0}", "1.0.0"));
        assertEquals("§cBroken {", LocaleLoader.formatString("&cBroken {", "A"));
        assertTrue(LocaleLoader.hasKey("mcMMO.NoPermission"));
        assertFalse(LocaleLoader.hasKey("Guides.Mining.Section.99999"));
    }

    @Test public void allShippedLanguagesCanGenerateAndReload() {
        for (String name : ("cs_CZ cy da de en_US es et_EE fi fr hr_HR hu_HU id it ja_JP ko lt lv nl no pl pl_PL pt_BR pt_PT ru sv th_TH tr_TR zh_CN zh_TW").split(" ")) {
            Locale locale = LanguageCatalog.parseLocale(name);
            ResourceBundle b = ResourceBundle.getBundle("com.gmail.nossr50.locale.locale",locale);
            Map<String,String> expected = LanguageCatalog.defaults(b);
            assertFalse(name, expected.keySet().stream().anyMatch(key -> key.startsWith("Holiday.Anniversary.")));
            for (String key : expected.keySet()) {
                assertFalse(name + " " + key, key.matches("(?i).*(party|parties|ptp|allyprefix|invite|password|itemshare|xpshare|usage\\.teleport).*"));
            }
            assertTrue(name, expected.containsKey("Commands.Help.AdminChat"));
            assertTrue(name, expected.containsKey("Teleport.Cancelled"));
            assertEquals(name, expected, LanguageFile.parse(LanguageFile.render(expected, name), warnings::add));
        }
        assertTrue(warnings.toString(), warnings.isEmpty());
    }
}
