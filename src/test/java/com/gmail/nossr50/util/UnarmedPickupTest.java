package com.gmail.nossr50.util;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class UnarmedPickupTest {
    @Test public void equipmentIsRecognizedWithoutLoadingServerConfiguration() {
        for (String material : new String[]{"DIAMOND", "GOLD", "IRON", "STONE", "WOOD"}) {
            for (String tool : new String[]{"SWORD", "SPADE", "PICKAXE", "AXE"}) {
                assertTrue(matches(Material.valueOf(material + "_" + tool)));
            }
            assertFalse(matches(Material.valueOf(material + "_HOE")));
        }
        for (String material : new String[]{"DIAMOND", "GOLD", "IRON", "LEATHER"}) {
            for (String piece : new String[]{"HELMET", "CHESTPLATE", "LEGGINGS", "BOOTS"}) {
                assertTrue(matches(Material.valueOf(material + "_" + piece)));
            }
        }
        assertTrue(matches(Material.BOW));
        assertFalse(matches(Material.FISHING_ROD));
        assertFalse(matches(Material.CHAINMAIL_CHESTPLATE));
    }

    @Test public void regularDropsStillMatchAndEmptyStacksDoNot() {
        assertTrue(matches(Material.DIAMOND));
        assertTrue(matches(Material.LOG));
        assertTrue(matches(Material.WHEAT));
        assertTrue(matches(Material.ROTTEN_FLESH));
        assertFalse(matches(Material.AIR));
        assertFalse(ItemUtils.isUnarmedDrop(null));
    }

    private static boolean matches(Material material) {
        return ItemUtils.isUnarmedDrop(new ItemStack(material));
    }
}
