package com.gmail.nossr50.config;

import com.gmail.nossr50.datatypes.skills.XPGainReason;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/** Read the four combat skills once, without loading SkillType during config initialization. */
final class CombatSkillModes {
    private final Map<String, Mode> modes = new HashMap<>();

    CombatSkillModes(ConfigurationSection config, List<String> invalidKeys) {
        for (String name : new String[] {"Archery", "Axes", "Swords", "Unarmed"}) {
            String path = "Skills." + name + ".Enabled_For_";
            boolean pvp = readFlag(config, path + "PVP", invalidKeys);
            boolean pve = readFlag(config, path + "PVE", invalidKeys);
            modes.put(name.toUpperCase(Locale.ROOT), new Mode(pvp, pve));
        }
    }

    private static boolean readFlag(ConfigurationSection config, String key, List<String> invalidKeys) {
        if (config.contains(key) && !config.isBoolean(key)) {
            invalidKeys.add(key);
        }
        return config.getBoolean(key, false);
    }

    Mode get(String name) {
        return modes.get(name);
    }

    static final class Mode {
        final boolean pvp;
        final boolean pve;

        Mode(boolean pvp, boolean pve) {
            this.pvp = pvp;
            this.pve = pve;
        }

        boolean allows(XPGainReason reason) {
            if (reason == XPGainReason.PVP || reason == XPGainReason.SHARED_PVP || reason == XPGainReason.VAMPIRISM) {
                return pvp;
            }
            if (reason == XPGainReason.PVE || reason == XPGainReason.SHARED_PVE) {
                return pve;
            }
            return pvp || pve;
        }
    }
}
