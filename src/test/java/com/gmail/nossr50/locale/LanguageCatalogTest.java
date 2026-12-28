package com.gmail.nossr50.locale;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.yaml.snakeyaml.error.YAMLException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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
        assertTrue(messages.size() > 1100);
        assertTrue(messages.containsKey("Commands.Stats"));
        assertTrue(messages.containsKey("Commands.Stats.Self"));
        String yaml = LanguageFile.render(messages, "en_US");
        assertEquals(messages, LanguageFile.parse(yaml, warnings::add));
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertTrue(yaml.contains("NoPermission: \"&4Insufficient permissions.\""));
        assertEquals(17, messages.get("mcMMO.Description").split("\n").length);
    }

    @Test public void firstBootImportsExistingEditsAndNeverOverwrites() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("Head_Rewards.Messages.Invalid", "&eAlready redeemed!");
        config.set("Head_Rewards.Lore", Arrays.asList("&aTest", "", "%credits% for %victim%"));
        config.set("Commands.partychat.Chat_Prefix_Format", "[[RED]]{0} >");
        Path file = dir.getRoot().toPath().resolve("nested/lang.yml");
        LanguageCatalog first = new LanguageCatalog(Locale.US, config, file, warnings::add);
        assertEquals("§eAlready redeemed!", first.text("Head_Rewards.Messages.Invalid"));
        assertEquals("§aTest\n\n%credits% for %victim%", first.text("Head_Rewards.Lore"));
        assertEquals("§c{0} >", first.text("Chat.PartyPrefix"));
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
            assertEquals(name, expected, LanguageFile.parse(LanguageFile.render(expected, name), warnings::add));
        }
        assertTrue(warnings.toString(), warnings.isEmpty());
    }
}
