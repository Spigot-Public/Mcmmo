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
        assertEquals(616, messages.size());
        assertTrue(messages.containsKey("Commands.Stats"));
        assertTrue(messages.containsKey("Commands.Stats.Self"));
        String yaml = LanguageFile.render(messages, "en_US");
        assertEquals(messages, LanguageFile.parse(yaml, warnings::add));
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertTrue(yaml.contains("NoPermission: \"&cInsufficient permissions\""));
        assertFalse(messages.containsKey("MCMMO.Description"));
        assertFalse(yaml.contains("/mmoupdate"));
        assertEquals("Show the current database type", messages.get("Commands.Description.mmoshowdb"));
        assertEquals("{0}'s {1}", messages.get("Taming.Summon.Name.Format"));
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

    @Test public void upgradeRetiresBothToggleCommandsWithoutChangingCustomMessages() throws Exception {
        Path file = dir.newFile("lang.yml").toPath();
        String current = new String(Files.readAllBytes(Paths.get("docs", "lang.yml")), StandardCharsets.UTF_8)
                .replace("Admin Chat only &aOn", "&aCustom admin chat");
        String old = current.replace("\nCommands:\n", "\nCommands:\n"
                + "  Ability:\n    \"Off\": 'Off'\n    \"On\": 'On'\n    Toggle: 'Other {0}'\n"
                + "  Notifications:\n    \"Off\": 'Quiet'\n    \"On\": 'Loud'\n"
                + "  ToggleAbility: 'Personal preference'\n")
                .replace("\n  Description:\n    Skill:", "\n  Description:\n"
                        + "    mcability: 'Previous ability'\n    mcnotify: 'Previous notify'\n    Skill:")
                .replace("\n  Help:\n    AdminChat:", "\n  Help:\n    Ability: '/mcability {0}'\n    AdminChat:");
        assertTrue(old.contains("Previous notify") && old.contains("/mcability"));
        Files.write(file, old.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§aCustom admin chat", catalog.text("Commands.AdminChat.On"));
        assertEquals(current, new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        assertBackup(file, old.getBytes(StandardCharsets.UTF_8));
        new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertEquals(current, new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
    }

    @Test public void upgradeBacksUpThenPrunesWithoutLosingEdits() throws Exception {
        Map<String, String> messages = english();
        assertFalse(LanguageFile.render(messages, "en_US").contains("Holiday:"));
        assertNull(LanguageCatalog.class.getResource("locale_extra_holiday.properties"));
        String fallback = messages.remove("Commands.mcconvert.Failed");
        assertNotNull(fallback);
        messages.put("Holiday.Anniversary.Greeting", "&aOld greeting");
        messages.put("MCMMO.NoPermission", "&cCustom denial");
        Path file = dir.newFile().toPath();
        byte[] original = LanguageFile.render(messages, "en_US").getBytes(StandardCharsets.UTF_8);
        Files.write(file, original);

        LanguageCatalog upgraded = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertNull(upgraded.text("Holiday.Anniversary.Greeting"));
        assertEquals(upgraded.original("Commands.mcconvert.Failed"), upgraded.text("Commands.mcconvert.Failed"));
        assertEquals("§cCustom denial", upgraded.text("MCMMO.NoPermission"));
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertBackup(file, original);
        String updated = read(file);
        assertFalse(updated.contains("Holiday:"));
        assertEquals(fallback, LanguageFile.parse(updated, warnings::add).get("Commands.mcconvert.Failed"));
        assertTrue(updated.contains("&cCustom denial"));
        new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals(updated, read(file));
        assertBackup(file, original);
    }

    @Test public void oldGeneratedFilesLoseOnlyRetiredSections() throws Exception {
        byte[] old = ("# MCMMO | lang.yml\r\n# Generated from locale en_US\r\n"
                + "Chat:\n  PartyPrefix: '[P]'\n  AllyPrefix: '[A]'\n  AdminPrefix: '&cStaff'\n"
                + "Commands:\n  Party:\n    Header: 'Old'\n  ptp:\n    Enabled: 'Old'\n"
                + "Party:\n  LevelUp: 'Old'\nMCMMO:\n  NoInvites: 'Old'\n").getBytes(StandardCharsets.UTF_8);
        Path file = dir.newFile().toPath();
        Files.write(file, old);
        LanguageCatalog upgraded = new LanguageCatalog(Locale.US, null, file, warnings::add);
        for (String key : Arrays.asList("Chat.PartyPrefix", "Chat.AllyPrefix", "Commands.Party.Header",
                "Commands.ptp.Enabled", "Party.LevelUp", "MCMMO.NoInvites")) {
            assertNull(key, upgraded.text(key));
        }
        assertEquals("§cStaff", upgraded.text("Chat.AdminPrefix"));
        assertNotNull(upgraded.text("Commands.mcconvert.Failed"));
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertBackup(file, old);
        assertFalse(read(file).contains("Party"));
        assertTrue(read(file).contains("&cStaff"));
        assertEquals(english().keySet(), LanguageFile.parse(read(file), warnings::add).keySet());
    }

    @Test public void currentCatalogStillWarnsAboutMisspelledKeys() throws Exception {
        Path file = dir.newFile().toPath();
        String yaml = LanguageFile.render(english(), "en_US").replace("NoPermission:", "NoPermision:");
        Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§cInsufficient permissions", catalog.text("MCMMO.NoPermission"));
        assertEquals(warnings.toString(), 1, warnings.size());
        assertTrue(warnings.get(0).contains("MCMMO.NoPermision"));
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
        String yaml = "MCMMO:\n  Description:\n    - \"&cOne, two\"\n    - \"O'Brien\"\n"
                + "  NoPermission: '&cPermission denied'\nMOTD:\n  Version: 'Bad {4}'\n"
                + "  PerksPrefix: 42\nScoreboard:\n  Header.PowerLevel: ''\n";
        Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog custom = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertNull(custom.text("MCMMO.Description"));
        assertEquals("§cPermission denied", custom.text("MCMMO.NoPermission"));
        for (String key : Arrays.asList("MOTD.Version", "MOTD.PerksPrefix", "Scoreboard.Header.PowerLevel", "Commands.Stats"))
            assertEquals(key, custom.original(key), custom.text(key));
        assertEquals(warnings.toString(), 3, warnings.size());
        assertArrayEquals(yaml.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(file));
    }

    @Test public void rejectInvalidWithoutTouchingIt() throws Exception {
        Path file = dir.newFile().toPath();
        for (String invalid : Arrays.asList("", "MCMMO: [", "MCMMO:\n  NoPermission: 'a'\n  NoPermission: 'b'",
                "MCMMO: &a\n  x: *a", "!!java.lang.Runtime {}")) {
            byte[] bytes = invalid.getBytes(StandardCharsets.UTF_8);
            Files.write(file, bytes);
            warnings.clear();
            LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
            assertEquals("§cInsufficient permissions", catalog.text("MCMMO.NoPermission"));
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
        String yaml = LanguageFile.render(english(), "en_US").replace("&cInsufficient permissions", "&cMine!");
        Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog translated = new LanguageCatalog(Locale.GERMAN, null, file, warnings::add);
        assertEquals("§cMine!", translated.text("MCMMO.NoPermission"));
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
        assertTrue(LocaleLoader.hasKey("MCMMO.NoPermission"));
        assertFalse(LocaleLoader.hasKey("Guides.Mining.Section.99999"));
    }

    @Test public void allShippedLanguagesCanGenerateAndReload() throws Exception {
        for (String name : ("cs_CZ cy da de en_US es et_EE fi fr hr_HR hu_HU id it ja_JP ko lt lv nl no pl pl_PL pt_BR pt_PT ru sv th_TH tr_TR zh_CN zh_TW").split(" ")) {
            Locale locale = LanguageCatalog.parseLocale(name);
            ResourceBundle b = ResourceBundle.getBundle("com.gmail.nossr50.locale.locale",locale);
            Map<String,String> expected = LanguageCatalog.defaults(b);
            String rendered = LanguageFile.render(expected, name);
            assertTrue(name, rendered.startsWith("# MCMMO | lang.yml | format 8"));
            assertTrue(name, rendered.contains("\nMCMMO:\n  Prefix:"));
            assertEquals(name, rendered, LanguageUpgrade.normalizeBrand(rendered));
            assertFalse(name, rendered.contains("Vault:"));
            assertFalse(name, rendered.contains("\nConsole:"));
            assertFalse(name, rendered.contains("\nValidation:"));
            assertFalse(name, rendered.contains("\nUpdateChecker:"));
            assertFalse(name, rendered.contains("AdminFailureNotice:"));
            assertTrue(name, expected.containsKey("Profile.Loading.Failure"));
            assertTrue(name, expected.containsKey("Profile.Loading.Success"));
            assertFalse(name, expected.keySet().stream().anyMatch(key -> key.startsWith("Holiday.")
                    || key.equals("MCMMO.Description") || key.contains("mchud") || key.contains("xplock")
                    || key.equals("Commands.ModDescription") || key.equals("Commands.Description.mmoupdate")));
            assertFalse(name, expected.get("Commands.Description.mmoshowdb").contains("/mmoupdate"));
            assertTrue(name, expected.get("Commands.Description.mcmmo").contains("/mcmmo help"));
            LanguageUpgrade rules = new LanguageUpgrade(name);
            for (String key : expected.keySet()) {
                assertFalse(name + " " + key, rules.retired(key));
                assertFalse(name + " " + key, key.matches("(?i).*(party|parties|ptp|allyprefix|invite|password|itemshare|xpshare|usage\\.teleport).*"));
            }
            assertTrue(name, expected.containsKey("Woodcutting.Ability.Ready"));
            assertTrue(name, expected.containsKey("Woodcutting.Ability.Lower"));
            assertTrue(name, expected.containsKey("Taming.Combat.Bleeding.Stopped"));
            assertTrue(name, expected.containsKey("Commands.Help.AdminChat"));
            assertTrue(name, expected.containsKey("Teleport.Cancelled"));
            assertEquals(name, expected, LanguageFile.parse(LanguageFile.render(expected, name), warnings::add));
        }
        assertTrue(warnings.toString(), warnings.isEmpty());
    }

    private static String read(Path file) throws Exception {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static void assertBackup(Path file, byte[] bytes) throws Exception {
        try (java.util.stream.Stream<Path> files = Files.list(file.resolveSibling("recovery"))) {
            Path[] copies = files.toArray(Path[]::new);
            assertEquals(1, copies.length);
            assertArrayEquals(bytes, Files.readAllBytes(copies[0]));
        }
    }

    @Test public void upgradeRecognizesExactDefaultsButKeepsCustomTextAndNotes() throws Exception {
        Path file = dir.newFile().toPath();
        String old = "# MCMMO | lang.yml | format 2\n# Generated from locale en_US\n"
                + "# My notes\nMCMMO:\n  Description: ['Obsolete']\n"
                + "  NoPermission: '&cAccess #1' # custom denial\n"
                + "Commands:\n  Description:\n    mcmmo: 'Our own text'\n"
                + "    mmoshowdb: 'Show the name of the current database type (for later use with /mmoupdate)'\n"
                + "  xplock:\n    locked: 'obsolete'\nKraken:\n  Name: 'obsolete'\n"
                + "Head_Rewards:\n  Lore: ['First', '', 'Last']\nLocal:\n  Note: 'Keep me'\n";
        byte[] bytes = old.replace("\n", "\r\n").getBytes(StandardCharsets.UTF_8);
        Files.write(file, bytes);
        LanguageCatalog active = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertBackup(file, bytes);
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("Local.Note"));
        String output = read(file);
        Map<String, String> values = LanguageFile.parse(output, warnings::add);
        assertEquals("Keep me", values.get("Local.Note"));
        assertNull(active.text("Local.Note"));
        assertTrue(output.contains("# My notes\r\n"));
        assertTrue(output.contains("# custom denial\r\n"));
        assertFalse(values.containsValue("obsolete"));
        assertFalse(values.containsKey("MCMMO.Description"));
        assertFalse(output.contains("/mmoupdate"));
        assertFalse(output.contains("Kraken"));
        assertEquals("Our own text", values.get("Commands.Description.mcmmo"));
        assertEquals("&cAccess #1", values.get("MCMMO.NoPermission"));
        assertEquals("First\n\nLast", values.get("Head_Rewards.Lore"));
        assertEquals(active.original("Commands.Description.mmoshowdb"), active.text("Commands.Description.mmoshowdb"));
        assertEquals("flatfile", values.get("Commands.Database.Flatfile"));
    }

    @Test public void editedTextMatchingAnOldDefaultRemainsEditableAfterUpgrade() throws Exception {
        Path file = dir.newFile("lang.yml").toPath();
        Map<String, String> data = english();
        data.put("Commands.Help.Skill", "&3 /<skill>{0}");
        String current = LanguageFile.render(data, "en_US");
        Files.write(file, current.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog live = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§3 /<skill>{0}", live.text("Commands.Help.Skill"));
        assertEquals(current, read(file));
        assertFalse(Files.exists(file.resolveSibling("recovery")));
    }

    @Test public void overwriteDisabledStagesACompleteCopyAndKeepsTheOriginal() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("General.Config_Update_Overwrite", false);
        Path file = dir.newFile("lang.yml").toPath();
        Path preview = file.resolveSibling("lang.yml.new");
        String old = "# MCMMO | lang.yml | format 2\n# Generated from locale en_US\n"
                + "MCMMO:\n  Description: 'Old'\n  NoPermission: 'Custom'\n";
        Files.write(file, old.getBytes(StandardCharsets.UTF_8));
        for (int i = 0; i < 2; i++) {
            new LanguageCatalog(Locale.US, config, file, warnings::add);
            assertEquals(old, read(file));
            assertFalse(Files.exists(file.resolveSibling("recovery")));
            Map<String, String> data = LanguageFile.parse(read(preview), warnings::add);
            assertEquals(english().keySet(), data.keySet());
            assertEquals("Custom", data.get("MCMMO.NoPermission"));
            assertTrue(warnings.toString(), warnings.isEmpty());
        }
        Files.write(preview, "my edits".getBytes(StandardCharsets.UTF_8));
        new LanguageCatalog(Locale.US, config, file, warnings::add);
        assertEquals(old, read(file));
        assertEquals("my edits", read(preview));
        assertEquals(1, warnings.size());
    }

    @Test public void unsafeUpgradesPreserveTheOriginal() throws Exception {
        Path file = dir.newFile().toPath();
        String header = "# MCMMO | lang.yml | format 2\n# Generated from locale en_US\n";
        for (String yaml : Arrays.asList(header + "MOTD:\n  Version: 'Bad {4}'\n",
                header + "MCMMO:\n  NoPermission: 123\n", header + "MCMMO: [\n",
                header.replace("format 2", "format 9") + "MCMMO:\n  NoPermission: 'Future'\n",
                "MCMMO:\n  NoPermission: 'Handwritten'\n")) {
            Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));
            new LanguageCatalog(Locale.US, null, file, warnings::add);
            assertEquals(yaml, read(file));
            assertFalse(Files.exists(file.resolveSibling("recovery")));
        }
        warnings.clear();
        Files.createFile(file.resolveSibling("recovery"));
        String yaml = header + "MCMMO:\n  NoPermission: 'Keep this'\n";
        Files.write(file, yaml.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog loaded = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("Keep this", loaded.text("MCMMO.NoPermission"));
        assertEquals(yaml, read(file));
        assertEquals(1, warnings.size());
        assertTrue(warnings.get(0).contains("update skipped"));
    }

    @Test public void mixedCaseHeaderAndCustomMessagesSurviveRenameOnce() throws Exception {
        Path file = dir.newFile("lang.yml").toPath();
        String text = "# mcMMO | lang.yml | format 4\n# Generated from locale en_US\n"
                + "mcMMO:\n  Prefix: '&7[mcMMO]'\n  NoPermission: '&4None'\n"
                + "  PlayerNotFound: '&eCustom'\n  IncorrectUsage: 'Try %usage%'\n"
                + "MOTD:\n  Version: '&bmcMMO v{0}'\n";
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§7[MCMMO]", catalog.text("MCMMO.Prefix"));
        assertEquals("§4None", catalog.display("MCMMO.NoPermission"));
        assertEquals("§eCustom", catalog.display("MCMMO.PlayerNotFound"));
        assertEquals("Try %usage%", catalog.display("MCMMO.IncorrectUsage"));
        assertEquals("§bMCMMO v{0}", catalog.display("MOTD.Version"));
        assertEquals(LocaleLoader.getString("MCMMO.InGameOnly"), LocaleLoader.getString("mcMMO.InGameOnly"));
        byte[] upgraded = Files.readAllBytes(file);
        assertTrue(new String(upgraded, StandardCharsets.UTF_8).startsWith("# MCMMO | lang.yml | format 8"));
        new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertArrayEquals(upgraded, Files.readAllBytes(file));
        try (java.util.stream.Stream<Path> paths = Files.list(file.getParent().resolve("recovery"))) {
            Path[] backups = paths.toArray(Path[]::new);
            assertEquals(1, backups.length);
            assertArrayEquals(text.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(backups[0]));
        }
        assertTrue(warnings.toString(), warnings.isEmpty());
    }

    @Test public void upgradeSkillsPreservesSharedEffectsAndOtherCustomizations() throws Exception {
        Path file = dir.newFile("lang.yml").toPath();
        String old = "# MCMMO | lang.yml | format 6\n# Generated from locale en_US\n"
                + "MCMMO:\n  Prefix: '&e[Skills]'\n  NoPermission: '&cDenied'\n"
                + "Axes:\n  Ability:\n    Lower: ''\n    Ready: '&aAxe ready'\n"
                + "Archery:\n  SkillName: 'Removed'\nUnarmed:\n  SkillName: 'Removed'\n"
                + "Swords:\n  Combat:\n    Bleeding.Stopped: '&7Bleeding stopped'\n"
                + "Guides:\n  Swords:\n    Section.1: ['Removed']\n"
                + "Ability:\n  Name:\n    BERSERK: 'Removed'\nCommands:\n  XPGain.Axes: 'Removed'\n"
                + "Combat:\n  TargetDazed: 'Removed'\nSkills:\n  Disarmed: 'Removed'\n";
        Files.write(file, old.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog active = new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertEquals("§e[Skills] §aAxe ready", active.display("Woodcutting.Ability.Ready"));
        assertEquals("", active.display("Woodcutting.Ability.Lower"));
        assertEquals("§e[Skills] §7Bleeding stopped", active.display("Taming.Combat.Bleeding.Stopped"));
        Map<String, String> expected = english();
        expected.put("MCMMO.Prefix", "&e[Skills]");
        expected.put("MCMMO.NoPermission", "&cDenied");
        expected.put("Woodcutting.Ability.Lower", "");
        expected.put("Woodcutting.Ability.Ready", "&aAxe ready");
        expected.put("Taming.Combat.Bleeding.Stopped", "&7Bleeding stopped");
        String updated = read(file);
        assertEquals(expected, LanguageFile.parse(updated, warnings::add));
        new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertTrue(warnings.toString(), warnings.isEmpty());
        assertEquals(updated, read(file));
        assertBackup(file, old.getBytes(StandardCharsets.UTF_8));
    }

    @Test public void retireDiagnosticsAndUpdaterWithoutLosingPlayerText() throws Exception {
        Path file = dir.newFile("lang.yml").toPath();
        String custom = new String(Files.readAllBytes(Paths.get("docs", "lang.yml")), StandardCharsets.UTF_8)
                .replace("&cInsufficient permissions", "&eServer denial")
                .replace("&aYour MCMMO profile has been loaded.", "&aReady")
                .replace("*Console*", "Staff Console");
        String previous = custom.replace("format 8", "format 5")
                .replace("Profile:\n  Loading:\n", "Profile:\n  Loading:\n    AdminFailureNotice: 'Old notice {0}'\n")
                + "\n# Server notices and warnings. Keep the numbered values for troubleshooting.\n"
                + "Console:\n  Vault:\n    Connected: 'Old connection {0}'\n    LookupFailed: 'Old failure'\n"
                + "  Updater:\n    InvalidKey: 'Old key'\n  Plugin:\n    EnableFailed: 'Overridden'\n"
                + "Validation:\n  Positive: 'Overridden'\nUpdateChecker:\n  Outdated: 'Overridden'\n";
        Files.write(file, previous.getBytes(StandardCharsets.UTF_8));
        LanguageCatalog catalog = new LanguageCatalog(Locale.US, null, file, warnings::add);
        for (String key : Arrays.asList("Console.Vault.Connected", "Console.Vault.LookupFailed",
                "Console.Plugin.EnableFailed", "Validation.Positive", "UpdateChecker.Outdated",
                "Console.Updater.InvalidKey", "Profile.Loading.AdminFailureNotice")) {
            assertNull(key, catalog.text(key));
        }
        assertEquals("§eServer denial", catalog.display("MCMMO.NoPermission"));
        assertEquals("§aReady", catalog.text("Profile.Loading.Success"));
        assertEquals("Staff Console", catalog.text("Commands.Chat.Console"));
        assertEquals(custom, new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
        new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertTrue(warnings.toString(), warnings.isEmpty());
        try (java.util.stream.Stream<Path> paths = Files.list(file.getParent().resolve("recovery"))) {
            Path[] backups = paths.toArray(Path[]::new);
            assertEquals(1, backups.length);
            assertArrayEquals(previous.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(backups[0]));
        }
    }

    @Test public void conflictingLanguageSectionsCannotOverwriteEitherSet() throws Exception {
        Path file = dir.newFile("lang.yml").toPath();
        String text = "# mcMMO | lang.yml | format 4\n# Generated from locale en_US\n"
                + "mcMMO:\n  Prefix: 'One'\nMCMMO:\n  Prefix: 'Two'\n";
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
        new LanguageCatalog(Locale.US, null, file, warnings::add);
        assertArrayEquals(text.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(file));
        assertTrue(warnings.toString(), warnings.stream().anyMatch(w -> w.contains("Duplicate key")));
    }
}
