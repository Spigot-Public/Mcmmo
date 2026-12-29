package com.gmail.nossr50.config;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.configuration.file.FileConfiguration;

/** One-time conversion of generated settings. Never infer obsolete keys from an unknown name. */
final class SkillConfigUpgrade {
    private static final List<String> RETIRED = Arrays.asList("Archery", "Axes", "Swords", "Unarmed");
    final Set<String> removed = new HashSet<>();
    final Set<String> moved = new HashSet<>();
    final Set<String> parents = new HashSet<>();

    boolean changed() {
        return !removed.isEmpty() || !parents.isEmpty();
    }

    boolean hasDescendants(String prefix, boolean bundled) {
        for (String key : bundled ? moved : removed) {
            if (key.startsWith(prefix)) return true;
        }
        return false;
    }

    void apply(String file, FileConfiguration config, FileConfiguration defaults) {
        switch (file) {
            case "config.yml":
                move(config, "Particles.Greater_Impact", "Particles.Pummel");
                remove(config, "Particles.Greater_Impact");
                for (String ability : Arrays.asList("Berserk", "Serrated_Strikes", "Skull_Splitter")) {
                    remove(config, "Abilities.Cooldowns." + ability);
                    remove(config, "Abilities.Max_Seconds." + ability);
                }
                for (String skill : RETIRED) {
                    remove(config, "Skills." + skill);
                    remove(config, "Hardcore.Death_Stat_Loss.Enabled." + skill);
                    remove(config, "Hardcore.Vampirism.Enabled." + skill);
                }
                break;
            case "advanced.yml":
                for (String damage : Arrays.asList("DamagePlayer", "DamageMobs")) {
                    move(config, "Skills.Swords.Bleed." + damage, "Skills.Taming.Gore." + damage);
                }
                for (String skill : RETIRED) remove(config, "Skills." + skill);
                break;
            case "experience.yml":
                remove(config, "Experience.Archery");
                for (String skill : RETIRED) {
                    remove(config, "Experience_Formula.Modifier." + skill);
                    remove(config, "Diminished_Returns.Threshold." + skill);
                }
                break;
            case "child.yml":
                for (String child : defaults.getKeys(false)) {
                    if (!config.isList(child)) continue;
                    List<String> names = config.getStringList(child);
                    if (names.removeIf(name -> RETIRED.stream().anyMatch(name::equalsIgnoreCase)) || names.isEmpty()) {
                        config.set(child, names.isEmpty() ? defaults.getStringList(child) : names);
                        parents.add(child);
                    }
                }
                break;
            default:
                break;
        }
    }

    private void move(FileConfiguration config, String from, String to) {
        if (config.contains(to)) return;
        Object value = config.get(from);
        if (value instanceof Number || value instanceof Boolean) {
            config.set(to, value);
            moved.add(to);
        }
    }

    private void remove(FileConfiguration config, String key) {
        if (config.contains(key)) {
            config.set(key, null);
            removed.add(key);
        }
    }
}
