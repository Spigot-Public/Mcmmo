package com.gmail.nossr50.config.skills.alchemy;

import java.util.List;
import java.util.Locale;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionType;

/** Translates readable recipe definitions to the durability used by 1.8 potion items. */
public final class LegacyPotionData {
    private static final int UPGRADED = 0x20;
    private static final int EXTENDED = 0x40;
    private static final int DRINKABLE = 0x2000;
    private static final int SPLASH = 0x4000;

    private LegacyPotionData() {}

    /**
     * Reads a section containing Material and PotionData (or a numeric legacy key).
     * The first custom effect identifies UNCRAFTABLE potions.
     *
     * @throws IllegalArgumentException if the definition has no valid 1.8 representation
     */
    public static short read(ConfigurationSection section, List<PotionEffect> effects) {
        return read(section, effects, "POTION");
    }

    public static short read(ConfigurationSection section, List<PotionEffect> effects, String defaultMaterial) {
        String key = section.getName();
        String material = section.getString("Material", defaultMaterial);
        boolean splash = "SPLASH_POTION".equalsIgnoreCase(material);
        if (!splash && !"POTION".equalsIgnoreCase(material)) {
            throw new IllegalArgumentException("Unsupported Material " + material);
        }
        if (section.contains("Extended") || section.contains("Upgraded") || section.contains("PotionType")) {
            throw new IllegalArgumentException("PotionType, Extended and Upgraded belong under PotionData");
        }

        // Old files already encode the full damage value, including custom and splash bits.
        if (!section.contains("PotionData")) {
            if (!key.matches("[0-9]+")) {
                throw new IllegalArgumentException("Named potions require PotionData.PotionType");
            }

            short value = Short.parseShort(key);
            if (section.contains("Material") && splash != ((value & SPLASH) != 0)) {
                throw new IllegalArgumentException("Material conflicts with legacy data value " + value);
            }
            return value;
        }

        ConfigurationSection data = section.getConfigurationSection("PotionData");
        if (data == null || !data.isString("PotionType")) {
            throw new IllegalArgumentException("Missing PotionData.PotionType");
        }
        for (String field : data.getKeys(false)) {
            if (!"PotionType".equals(field) && !"Extended".equals(field) && !"Upgraded".equals(field)) {
                throw new IllegalArgumentException("Unknown setting PotionData." + field);
            }
        }

        String type = data.getString("PotionType").trim().toUpperCase(Locale.ENGLISH);
        boolean extended = flag(data, "Extended");
        boolean upgraded = flag(data, "Upgraded");
        if (extended && upgraded) {
            throw new IllegalArgumentException("Extended and Upgraded cannot both be true");
        }

        int value = encode(type, splash, extended, upgraded, effects);
        if (key.matches("[0-9]+") && Short.parseShort(key) != value) {
            throw new IllegalArgumentException("PotionData conflicts with numeric identifier " + key);
        }
        return (short) value;
    }

    private static boolean flag(ConfigurationSection data, String name) {
        if (data.contains(name) && !data.isBoolean(name)) {
            throw new IllegalArgumentException("PotionData." + name + " must be true or false");
        }
        return data.getBoolean(name, false);
    }

    private static int encode(String type, boolean splash, boolean extended, boolean upgraded, List<PotionEffect> effects) {
        int variant = extended ? EXTENDED : upgraded ? UPGRADED : 0;
        if ("UNCRAFTABLE".equals(type)) {
            if (effects.isEmpty()) {
                throw new IllegalArgumentException("UNCRAFTABLE requires at least one effect");
            }
            // MCMMO reserves bits 8-12 for the primary effect ID. These potions omit bit 13.
            return (effects.get(0).getType().getId() << 8) | variant | (splash ? SPLASH : 0);
        }

        if ("WATER".equals(type) || "AWKWARD".equals(type) || "THICK".equals(type)) {
            if (splash || extended || upgraded) {
                throw new IllegalArgumentException("Unsupported 1.8 variant for " + type);
            }
            return "WATER".equals(type) ? 0 : "AWKWARD".equals(type) ? 16 : 32;
        }

        if ("MUNDANE".equals(type)) {
            if (upgraded || (splash && extended)) {
                throw new IllegalArgumentException("Unsupported 1.8 variant for MUNDANE");
            }
            return extended ? EXTENDED : splash ? SPLASH : DRINKABLE;
        }

        PotionType potion = PotionType.valueOf(type);
        if ((upgraded && potion.getMaxLevel() < 2) || (extended && potion.isInstant())) {
            throw new IllegalArgumentException("Unsupported 1.8 variant for " + type);
        }

        return potion.getDamageValue() | variant | (splash ? SPLASH : DRINKABLE);
    }
}
