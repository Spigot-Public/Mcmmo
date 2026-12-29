package com.gmail.nossr50.util;

import java.util.List;
import org.bukkit.ChatColor;
import org.bukkit.inventory.meta.ItemMeta;
import com.gmail.nossr50.locale.LocaleLoader;

/**
 * Keep the original item format when labels are unchanged. If the server edits
 * a label, tag that lore line with a short, nonprinting item-specific color
 * suffix so a later translation cannot turn a pickaxe into a wing or leave a
 * temporary ability enchantment on a tool.
 */
public enum ItemMarker {
    WING("Item.ChimaeraWing.Name", "\u00a70\u00a76\u00a71\u00a7r"),
    FLUX("Item.FluxPickaxe.Name", "\u00a70\u00a76\u00a72\u00a7r"),
    ABILITY(null, "\u00a70\u00a76\u00a73\u00a7r");

    private final String nameKey;
    private final String labelKey;
    private final String legacyLabel;
    private final String suffix;

    ItemMarker(String nameKey, String suffix) {
        this.nameKey = nameKey;
        this.labelKey = nameKey == null ? "Item.AbilityMarker" : "Item.Generic.Marker";
        // Old items have no hidden suffix. Their original case is part of the saved lore.
        this.legacyLabel = nameKey == null ? "mcMMO Ability Tool" : "mcMMO Item";
        this.suffix = suffix;
    }

    public String line() {
        String label = LocaleLoader.getString(labelKey);
        boolean original = (label.equals(legacyLabel) || label.equals(LocaleLoader.getBundledString(labelKey)))
                && (nameKey == null || LocaleLoader.getString(nameKey).equals(LocaleLoader.getBundledString(nameKey)));
        return original ? label : label + suffix;
    }

    boolean matches(ItemMeta meta) {
        if (nameKey == null || !meta.hasDisplayName() || !meta.hasLore()) return false;
        List<String> lore = meta.getLore();
        if (lore.isEmpty()) return false;
        String first = lore.get(0);
        if (first.endsWith(WING.suffix)) return this == WING;
        if (first.endsWith(FLUX.suffix)) return this == FLUX;
        return (lore.contains(legacyLabel) || lore.contains(LocaleLoader.getBundledString(labelKey)))
                && meta.getDisplayName().equals(ChatColor.GOLD + LocaleLoader.getBundledString(nameKey));
    }

    public boolean removeFrom(List<String> lore) {
        if (this != ABILITY) return false;
        String original = LocaleLoader.getBundledString(labelKey);
        for (int i = lore.size() - 1; i >= 0; i--) {
            String line = lore.get(i);
            if (line.endsWith(suffix) || line.equals(legacyLabel) || line.equals(original)) {
                lore.remove(i);
                return true;
            }
        }
        return false;
    }
}
