package com.gmail.nossr50.config;

import java.util.Arrays;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import static org.junit.Assert.*;

public class SkillConfigUpgradeTest {
    private static YamlConfiguration read(String text) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(text);
        return config;
    }

    private static String update(String file, String text, String template) throws InvalidConfigurationException {
        YamlConfiguration config = read(text);
        YamlConfiguration defaults = read(template);
        SkillConfigUpgrade upgrade = new SkillConfigUpgrade();
        upgrade.apply(file, config, defaults);
        return ConfigUpdater.update(text, template, config, upgrade);
    }

    @Test public void preserveCustomSettingsAndScopeRemovalToOwnedKeys() throws Exception {
        String template = "Skills:\n  Taming:\n    Level_Cap: 2000\nParticles:\n  Pummel: false\n";
        String input = "# keep me\nSkills:\n  Archery:\n    Level_Cap: 40\n  Axes: {Level_Cap: 30}\n"
                + "  # local cap\n  Taming:\n    Level_Cap: 456  # preserve this\n  Swords: {}\n  Unarmed: {}\n"
                + "Particles:\n  Greater_Impact: true\nCustom:\n  Axes: 99";
        String output = update("config.yml", input.replace("\n", "\r\n"), template);
        assertTrue(output.contains("# keep me\r\n"));
        assertTrue(output.contains("# local cap\r\n  Taming:\r\n    Level_Cap: 456  # preserve this\r\n"));
        assertFalse(output.replace("\r\n", "").contains("\n"));
        assertTrue(read(output).getBoolean("Particles.Pummel"));
        assertEquals(99, read(output).getInt("Custom.Axes"));
        assertEquals(1, read(output).getConfigurationSection("Skills").getKeys(false).size());
        assertEquals(output, update("config.yml", output, template));
    }

    @Test public void tamingKeepsExplicitValuesAndInheritsOtherDamage() throws Exception {
        String template = "Skills:\n  Taming:\n    Gore:\n      DamagePlayer: 1.0\n      DamageMobs: 2.0\n";
        String input = "Skills:\n  Swords:\n    Bleed:\n      DamagePlayer: 4.5\n      DamageMobs: 3\n"
                + "  Taming:\n    Gore:\n      DamagePlayer: 1.25\n";
        YamlConfiguration result = read(update("advanced.yml", input, template));
        assertFalse(result.contains("Skills.Swords"));
        assertEquals(1.25, result.getDouble("Skills.Taming.Gore.DamagePlayer"), 0);
        assertEquals(3, result.getInt("Skills.Taming.Gore.DamageMobs"));
    }

    @Test public void keepValidParentsAndUseDefaultsForEmptyLists() throws Exception {
        String template = "Salvage: [Fishing, Repair]\nSmelting: [Mining, Repair]\n";
        String input = "Salvage: [acrobatics, AXES]\nSmelting:\n  - Unarmed\n  - swords\n";
        YamlConfiguration result = read(update("child.yml", input, template));
        assertEquals(Arrays.asList("acrobatics"), result.getStringList("Salvage"));
        assertEquals(Arrays.asList("Mining", "Repair"), result.getStringList("Smelting"));
        assertEquals(Arrays.asList("Mining", "Repair"),
                read(update("child.yml", "Salvage: [Repair]\nSmelting: []\n", template)).getStringList("Smelting"));
    }

    @Test public void removeOnlyOldExperiencePaths() throws Exception {
        String input = "Experience_Formula:\n  Modifier:\n    Mining: 1.2\n    Archery: 3\n"
                + "Diminished_Returns:\n  Threshold:\n    Axes: 200\n    Taming: 150\n"
                + "Experience:\n  Archery:\n    Distance_Multiplier: 2.0\n  Taming:\n    Wolf: 40\n";
        String expected = input.replace("    Archery: 3\n", "").replace("    Axes: 200\n", "")
                .replace("  Archery:\n    Distance_Multiplier: 2.0\n", "");
        assertEquals(expected, update("experience.yml", input, expected));
        assertEquals(input, update("unrelated.yml", input, input));
    }

    @Test(expected = InvalidConfigurationException.class)
    public void rejectUnsafeRewriteInsteadOfDroppingOtherValues() throws Exception {
        update("config.yml", "Skills: {Axes: {}, Mining: {Level_Cap: 100}}\n", "Skills:\n  Mining:\n    Level_Cap: 50\n");
    }
}
