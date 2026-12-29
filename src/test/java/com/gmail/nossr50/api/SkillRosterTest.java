package com.gmail.nossr50.api;

import com.gmail.nossr50.datatypes.skills.AbilityType;
import com.gmail.nossr50.datatypes.skills.SkillType;
import java.io.InputStream;
import java.util.Arrays;
import java.util.Map;
import java.util.Locale;
import org.yaml.snakeyaml.Yaml;
import org.junit.Test;

import static org.junit.Assert.*;

public class SkillRosterTest {
    @Test public void primaryAndDerivedSkillsMatchPublicApi() {
        assertEquals(Arrays.asList("ACROBATICS", "ALCHEMY", "EXCAVATION", "FISHING", "HERBALISM",
                "MINING", "REPAIR", "TAMING", "WOODCUTTING"), SkillAPI.getNonChildSkills());
        assertEquals(Arrays.asList("SALVAGE", "SMELTING"), SkillAPI.getChildSkills());
        assertEquals(11, SkillAPI.getSkills().size());
        assertEquals(5, AbilityType.values().length);
        assertFalse(ExperienceAPI.isSkillAvailable(null));
        for (String name : Arrays.asList("Archery", "Axes", "Swords", "Unarmed", "unknown")) {
            assertFalse(ExperienceAPI.isSkillAvailable(name));
            assertNull(SkillType.getSkill(name));
        }
    }

    @Test public void pluginDescriptorMatchesRosterAndHasNoOrphanedPermissions() throws Exception {
        try (InputStream input = getClass().getResourceAsStream("/plugin.yml")) {
            Map<?, ?> descriptor = (Map<?, ?>) new Yaml().load(input);
            Map<?, ?> commands = (Map<?, ?>) descriptor.get("commands");
            Map<?, ?> perms = (Map<?, ?>) descriptor.get("permissions");
            for (SkillType type : SkillType.values()) {
                String name = type.name().toLowerCase(Locale.ROOT);
                assertTrue(name, commands.containsKey(name));
                assertEquals(name, !type.isChildSkill(), perms.containsKey("mcmmo.unlock." + name));
                assertTrue(ExperienceAPI.isSkillAvailable(name));
            }
            for (String name : Arrays.asList("archery", "axes", "swords", "unarmed")) {
                assertFalse(commands.containsKey(name));
                for (Map.Entry<?, ?> entry : perms.entrySet()) {
                    assertAbsent(entry.getKey(), name);
                    Object children = ((Map<?, ?>) entry.getValue()).get("children");
                    if (children instanceof Map) {
                        for (Object key : ((Map<?, ?>) children).keySet()) assertAbsent(key, name);
                    }
                }
            }
        }
    }

    private static void assertAbsent(Object key, String name) {
        String node = key.toString();
        assertFalse(node, Arrays.asList(node.split("\\.")).contains(name));
    }
}
