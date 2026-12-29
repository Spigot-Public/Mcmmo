package com.gmail.nossr50.util;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.bukkit.ChatColor;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.Test;

import com.gmail.nossr50.locale.LocaleLoader;

import static org.junit.Assert.*;

public class ItemMarkerTest {
    private static ItemMeta item(String name, String... lines) {
        return (ItemMeta) Proxy.newProxyInstance(ItemMeta.class.getClassLoader(),
                new Class<?>[] {ItemMeta.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "hasDisplayName": return name != null;
                        case "getDisplayName": return name;
                        case "hasLore": return lines.length > 0;
                        case "getLore": return Arrays.asList(lines);
                        default: throw new AssertionError(method.getName());
                    }
                });
    }

    @Test public void oldAndNewLoreRequireTheCorrectGoldName() {
        String wing = LocaleLoader.getBundledString("Item.ChimaeraWing.Name");
        String pickaxe = LocaleLoader.getBundledString("Item.FluxPickaxe.Name");
        for (String marker : Arrays.asList("mcMMO Item", "MCMMO Item")) {
            ItemMeta feather = item(ChatColor.GOLD + wing, marker);
            ItemMeta tool = item(ChatColor.GOLD + pickaxe, "Custom lore", marker);
            assertTrue(ItemMarker.WING.matches(feather));
            assertFalse(ItemMarker.FLUX.matches(feather));
            assertTrue(ItemMarker.FLUX.matches(tool));
            assertFalse(ItemMarker.WING.matches(tool));
            assertFalse(ItemMarker.WING.matches(item(wing, marker)));
            assertFalse(ItemMarker.FLUX.matches(item(ChatColor.GOLD + "Other", marker)));
        }
        assertFalse(ItemMarker.WING.matches(item(ChatColor.GOLD + wing, "mcmmo item")));
        assertFalse(ItemMarker.FLUX.matches(item(ChatColor.GOLD + pickaxe, "mcMMO Ability Tool")));
    }

    @Test public void customTranslationsRemainDistinctEvenWithAnOldMarkerInTheDescription() {
        ItemMeta wing = item(ChatColor.GOLD + LocaleLoader.getBundledString("Item.FluxPickaxe.Name"),
                "Flügel\u00a70\u00a76\u00a71\u00a7r", "mcMMO Item");
        ItemMeta pickaxe = item(ChatColor.GOLD + "Pioche", "Outil\u00a70\u00a76\u00a72\u00a7r");
        assertTrue(ItemMarker.WING.matches(wing));
        assertFalse(ItemMarker.FLUX.matches(wing));
        assertTrue(ItemMarker.FLUX.matches(pickaxe));
        assertFalse(ItemMarker.WING.matches(pickaxe));
    }

    @Test public void temporaryBuffCleanupRemovesOnlyTheAbilityLine() {
        for (String marker : Arrays.asList("mcMMO Ability Tool", "MCMMO Ability Tool",
                "Werkzeug\u00a70\u00a76\u00a73\u00a7r")) {
            List<String> lore = new ArrayList<>(Arrays.asList("mcMMO Item", marker, "Custom lore"));
            assertTrue(ItemMarker.ABILITY.removeFrom(lore));
            assertEquals(Arrays.asList("mcMMO Item", "Custom lore"), lore);
            assertFalse(ItemMarker.ABILITY.removeFrom(lore));
        }
    }

    @Test public void newItemsUseOneBundledMarkerWithoutAnExtraSuffix() {
        assertEquals("MCMMO Item", ItemMarker.WING.line());
        assertEquals("MCMMO Item", ItemMarker.FLUX.line());
        assertEquals("MCMMO Ability Tool", ItemMarker.ABILITY.line());
    }
}
