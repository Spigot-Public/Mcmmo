package com.gmail.nossr50.util;

import java.lang.reflect.Proxy;
import java.util.Collections;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.Test;

import static org.junit.Assert.*;

public class ChimaeraWingTest {
    private static class Wing extends ItemStack {
        Wing(int amount) { super(Material.FEATHER, amount); }
        @Override public boolean isSimilar(ItemStack other) { return other instanceof Wing; }
        @Override public boolean hasItemMeta() { return true; }
        @Override public ItemMeta getItemMeta() {
            return (ItemMeta) Proxy.newProxyInstance(ItemMeta.class.getClassLoader(), new Class<?>[]{ItemMeta.class},
                    (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "hasDisplayName":
                            case "hasLore": return true;
                            case "getLore": return Collections.singletonList("Wing\u00a70\u00a76\u00a71\u00a7r");
                            default: throw new AssertionError(method.getName());
                        }
                    });
        }
    }

    private final ItemStack[] slots = {new Wing(3), new ItemStack(Material.STONE)};
    private int selected, teleports, syncs;
    private boolean allowed = true;
    private Runnable onTeleport = () -> {};
    private final PlayerInventory inventory = (PlayerInventory) Proxy.newProxyInstance(
            PlayerInventory.class.getClassLoader(), new Class<?>[]{PlayerInventory.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getHeldItemSlot": return selected;
                    case "getItem": return slots[(Integer) args[0]];
                    case "setItem": slots[(Integer) args[0]] = (ItemStack) args[1]; return null;
                    default: throw new AssertionError(method.getName());
                }
            });
    private final Player player = (Player) Proxy.newProxyInstance(
            Player.class.getClassLoader(), new Class<?>[]{Player.class}, (proxy, method, args) -> {
                switch (method.getName()) {
                    case "getInventory": return inventory;
                    case "sendMessage": return null;
                    case "teleport": teleports++; onTeleport.run(); return allowed;
                    case "updateInventory": syncs++; return null;
                    default: throw new AssertionError(method.getName());
                }
            });

    private boolean teleport(int cost) {
        return ChimaeraWing.teleportAndConsume(player, new Location(null, 0, 80, 0), 0, cost);
    }

    @Test public void cancelledTeleportPreservesWingsAndAllowsRetry() {
        allowed = false;
        assertFalse(teleport(2));
        assertEquals(3, slots[0].getAmount());
        assertEquals(0, syncs);
        allowed = true;
        assertTrue(teleport(2));
        assertEquals(1, slots[0].getAmount());
        assertTrue(teleport(1));
        assertNull(slots[0]);
        assertEquals(2, syncs);
    }

    @Test public void changedSlotOrInsufficientStackNeverStartsTeleport() {
        selected = 1;
        assertFalse(teleport(1));
        selected = 0;
        assertFalse(teleport(4));
        assertEquals(0, teleports);
        assertEquals(3, slots[0].getAmount());
    }

    @Test public void teleportListenerCannotCauseAnotherItemToBeOverwritten() {
        ItemStack stone = slots[1];
        onTeleport = () -> selected = 1;
        assertTrue(teleport(1));
        assertSame(stone, slots[1]);
        assertEquals(2, slots[0].getAmount());
        selected = 0;
        onTeleport = () -> slots[0] = stone;
        assertTrue(teleport(1));
        assertSame(stone, slots[0]);
        assertEquals(1, syncs);
    }
}
