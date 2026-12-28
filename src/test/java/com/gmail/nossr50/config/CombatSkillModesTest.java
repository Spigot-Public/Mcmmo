package com.gmail.nossr50.config;

import com.gmail.nossr50.datatypes.skills.XPGainReason;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import static org.junit.Assert.*;

public class CombatSkillModesTest {
    private static final String[] SKILLS = {"Archery", "Axes", "Swords", "Unarmed"};

    @Test public void freshConfigDisablesBothModesForOnlyTheFourWeaponSkills() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        try (InputStreamReader reader = new InputStreamReader(
                getClass().getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)) {
            config.load(reader);
        }
        List<String> invalid = new ArrayList<>();
        CombatSkillModes modes = new CombatSkillModes(config, invalid);
        for (String name : SKILLS) {
            String prefix = "Skills." + name + ".Enabled_For_";
            assertEquals(Boolean.FALSE, config.get(prefix + "PVP"));
            assertEquals(Boolean.FALSE, config.get(prefix + "PVE"));
            assertFalse(modes.get(name.toUpperCase(Locale.ROOT)).allows(XPGainReason.UNKNOWN));
        }
        assertTrue(invalid.isEmpty());
        assertNull(modes.get("TAMING"));
        assertNull(modes.get("ACROBATICS"));
    }

    @Test public void purchaseSwitchDoesNotAffectTargetModesOrSharedExperience() {
        for (boolean unlocks : new boolean[] {false, true}) {
            for (int mask = 0; mask < 4; mask++) {
                boolean pvp = (mask & 1) != 0;
                boolean pve = (mask & 2) != 0;
                for (String name : SKILLS) {
                    YamlConfiguration config = new YamlConfiguration();
                    config.set("Skill_Unlocks.Enabled", unlocks);
                    String prefix = "Skills." + name + ".Enabled_For_";
                    config.set(prefix + "PVP", pvp);
                    config.set(prefix + "PVE", pve);
                    CombatSkillModes modes = new CombatSkillModes(config, new ArrayList<String>());
                    CombatSkillModes.Mode mode = modes.get(name.toUpperCase(Locale.ROOT));
                    assertEquals(pvp, mode.allows(XPGainReason.PVP));
                    assertEquals(pvp, mode.allows(XPGainReason.SHARED_PVP));
                    assertEquals(pvp, mode.allows(XPGainReason.VAMPIRISM));
                    assertEquals(pve, mode.allows(XPGainReason.PVE));
                    assertEquals(pve, mode.allows(XPGainReason.SHARED_PVE));
                    assertEquals(pvp || pve, mode.allows(XPGainReason.UNKNOWN));
                    assertEquals(pvp || pve, mode.allows(XPGainReason.COMMAND));
                    for (String other : SKILLS) {
                        if (!other.equals(name)) {
                            assertFalse(modes.get(other.toUpperCase(Locale.ROOT)).allows(XPGainReason.UNKNOWN));
                        }
                    }
                }
            }
        }
    }

    @Test public void missingSettingsDefaultOffAndInvalidValuesReportTheExactPath() {
        YamlConfiguration config = new YamlConfiguration();
        String path = "Skills.Axes.Enabled_For_PVP";
        config.set(path, "maybe");
        List<String> invalid = new ArrayList<>();
        CombatSkillModes modes = new CombatSkillModes(config, invalid);
        assertEquals(Collections.singletonList(path), invalid);
        assertFalse(modes.get("AXES").pvp);
        assertFalse(modes.get("AXES").pve);
    }
}
