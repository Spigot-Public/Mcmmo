package com.gmail.nossr50.listeners;

import java.lang.reflect.Proxy;
import java.util.Collections;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class FurnaceListenerTest {
    @Test public void extractionChecksTheActualPlayerWithoutRereadingTheEmptiedSlot() {
        Player extractor = (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
                new Class<?>[]{Player.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getMetadata")) return Collections.emptyList();
                    throw new AssertionError(method.getName());
                });
        FurnaceExtractEvent event = new FurnaceExtractEvent(extractor, null, Material.IRON_INGOT, 8, 6);
        new InventoryListener(null).onFurnaceExtractEvent(event);
        assertEquals(6, event.getExpToDrop());
    }

    @Test public void emptyOrZeroXpEventsRequireNoFurnaceOrPlayerLookup() {
        InventoryListener listener = new InventoryListener(null);
        listener.onFurnaceExtractEvent(new FurnaceExtractEvent(null, null, Material.AIR, 1, 2));
        listener.onFurnaceExtractEvent(new FurnaceExtractEvent(null, null, Material.IRON_INGOT, 0, 2));
        listener.onFurnaceExtractEvent(new FurnaceExtractEvent(null, null, Material.IRON_INGOT, 1, 0));
    }
}
