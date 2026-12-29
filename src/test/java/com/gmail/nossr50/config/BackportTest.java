package com.gmail.nossr50.config;

import static org.junit.Assert.*;

import java.util.Collections;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.potion.PotionEffectType;
import org.junit.BeforeClass;
import org.junit.Test;

import com.gmail.nossr50.config.skills.alchemy.LegacyPotionData;
import com.gmail.nossr50.datatypes.skills.alchemy.AlchemyPotion;
import com.gmail.nossr50.datatypes.skills.alchemy.PotionStage;

public class BackportTest {
    @BeforeClass public static void registerStrength() {
        // A running CraftBukkit server populates the effect registry at boot.
        int id = PotionEffectType.INCREASE_DAMAGE.getId();
        if (PotionEffectType.getById(id) == null) {
            PotionEffectType.registerPotionEffectType(new PotionEffectType(id) {
                public boolean isInstant() { return false; }
                public double getDurationModifier() { return 1.0; }
                public String getName() { return "INCREASE_DAMAGE"; }
            });
        }
    }

    private short potion(String name, String type, boolean extended, boolean upgraded, boolean splash) {
        ConfigurationSection entry = new YamlConfiguration().createSection(name);
        if (type != null) {
            entry.set("Material", splash ? "SPLASH_POTION" : "POTION");
            entry.set("PotionData.PotionType", type);
            entry.set("PotionData.Extended", extended);
            entry.set("PotionData.Upgraded", upgraded);
        }
        return LegacyPotionData.read(entry, Collections.emptyList());
    }

    @Test public void equivalentRecipes() {
        assertEquals(8201, potion("base", "STRENGTH", false, false, false));
        assertEquals(8233, potion("strong", "STRENGTH", false, true, false));
        assertEquals(8265, potion("long", "STRENGTH", true, false, false));
        assertEquals(16425, potion("splash", "STRENGTH", false, true, true));
        assertEquals(16425, potion("16425", null, false, false, false));
        assertEquals(16, potion("awkward", "AWKWARD", false, false, false));
    }

    @Test(expected = IllegalArgumentException.class)
    public void conflictingVariants() {
        potion("invalid", "STRENGTH", true, true, false);
    }

    @Test(expected = IllegalArgumentException.class)
    public void conflictingLegacyNumber() {
        potion("8233", "STRENGTH", true, false, false);
    }

    private AlchemyPotion item(int damage) {
        return new AlchemyPotion((short) damage, null, Collections.emptyList(),
                Collections.emptyList(), Collections.emptyMap());
    }

    @Test public void stages() {
        assertEquals(PotionStage.ONE, PotionStage.getPotionStage(item(0), item(16)));
        assertEquals(PotionStage.TWO, PotionStage.getPotionStage(item(16), item(8201)));
        assertEquals(PotionStage.THREE, PotionStage.getPotionStage(item(8201), item(8233)));
        assertEquals(PotionStage.FOUR, PotionStage.getPotionStage(item(8233), item(16425)));
        assertEquals(PotionStage.FIVE, PotionStage.getPotionStage(item(8233), item(8265)));
    }

    @Test public void preserveExistingSettings() throws Exception {
        String original = "# Server settings\r\nGeneral:\r\n  Key: 'custom' # keep this\r\n";
        String template = "General:\n    Key: new\nSounds:\n    MasterVolume: 1.0\n";
        YamlConfiguration expected = new YamlConfiguration();
        expected.loadFromString(template);
        expected.set("General.Key", "custom");
        String output = ConfigUpdater.update(original, template, expected);
        assertTrue(output.contains(original));
        assertTrue(output.contains("MasterVolume: 1.0\r\n"));
        assertEquals(output, ConfigUpdater.update(output, template, expected));
    }

    @Test public void addNotificationDefaultWithoutChangingOtherAbilitySettings() throws Exception {
        String original = "Abilities:\n  Enabled: false\n  Messages: false # keep this\n  Cooldowns:\n    Super_Breaker: 53\n";
        String template = "Abilities:\n    Enabled: true\n    Messages: true\n    Notifications: true\n    Cooldowns:\n        Super_Breaker: 300\n";
        YamlConfiguration expected = new YamlConfiguration();
        expected.loadFromString(original);
        expected.set("Abilities.Notifications", true);
        String upgraded = ConfigUpdater.update(original, template, expected);
        assertEquals(original + "  Notifications: true\n", upgraded);
        String disabled = upgraded.replace("Notifications: true", "Notifications: false");
        expected.set("Abilities.Notifications", false);
        assertEquals(disabled, ConfigUpdater.update(disabled, template, expected));
    }

    @Test(expected = InvalidConfigurationException.class)
    public void rejectOverwritingSettings() throws Exception {
        YamlConfiguration expected = new YamlConfiguration();
        expected.set("Sound", false);
        ConfigUpdater.update("Sound: true\n", "Sound: false\n", expected);
    }
}
