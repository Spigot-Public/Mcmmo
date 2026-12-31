package com.gmail.nossr50.credits;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.junit.Test;

import static org.junit.Assert.*;

public class CreditMenuTest {
    private static YamlConfiguration bundled() throws Exception {
        YamlConfiguration values = new YamlConfiguration();
        try (InputStream input = CreditMenuTest.class.getResourceAsStream("/Credits.yml")) {
            assertNotNull(input);
            values.load(new InputStreamReader(input, StandardCharsets.UTF_8));
        }
        return values;
    }

    @Test public void refreshOnlyRebuildsButtonsWhenTheirInputsChange() throws Exception {
        assertEquals(20L, CreditMenu.REFRESH_TICKS);
        assertFalse(bundled().contains("MCMMOInventory.Refresh-Rate"));
        CreditMenu.Button button = new CreditMenu.Button();
        assertTrue(button.update(-1, 1, 2000, 0));
        assertFalse(button.update(-1, 1, 2000, 0));
        assertTrue(button.update(-1, 1, 2000, Long.MAX_VALUE));
        assertTrue(button.update(-1, 2, 2000, Long.MAX_VALUE));
        assertTrue(button.update(-1, 2, 3000, Long.MAX_VALUE));
        assertFalse(button.update(-1, 2, 3000, Long.MAX_VALUE));
        CreditMenu.Button toggle = new CreditMenu.Button();
        assertTrue(toggle.update(0, 0, 0, 0));
        assertTrue(toggle.update(1, 0, 0, 0));
        assertFalse(toggle.update(1, 0, 0, 0));
    }

    @Test public void changedOfferRequiresAFreshClickEvenAfterAnUnrelatedBalanceUpdate() {
        CreditMenu.Button button = new CreditMenu.Button();
        button.update(25000, 0, 0, 0);
        assertTrue(button.acceptsOffer(25000));
        button.update(-1, 0, 2000, 4);
        assertFalse(button.acceptsOffer(25000));
        button.update(25000, 0, 0, 0);
        button.update(25000, 0, 0, 5);
        assertFalse(button.acceptsOffer(-1));
        assertFalse(button.acceptsOffer(25000));
        assertTrue(button.acceptsOffer(25000));
        button.update(50000, 0, 0, 5);
        assertFalse(button.acceptsOffer(25000));
        assertFalse(button.acceptsOffer(50000));
        assertTrue(button.acceptsOffer(50000));
    }

    @Test public void sameTickChangesKeepTheLatestBalanceAndEveryReplyInOrder() {
        UUID from = UUID.randomUUID();
        UUID to = UUID.randomUUID();
        CreditTasks.Batch batch = new CreditTasks.Batch();
        StringBuilder order = new StringBuilder();
        batch.add(Collections.singletonMap(from, 7L), () -> order.append('a'));
        batch.add(Collections.singletonMap(to, 2L), () -> order.append('b'));
        batch.add(Collections.singletonMap(from, 5L), null);
        batch.add(Collections.emptyMap(), () -> order.append('c'));
        assertEquals(2, batch.balances.size());
        assertEquals(Long.valueOf(5), batch.balances.get(from));
        assertEquals(Long.valueOf(2), batch.balances.get(to));
        batch.replies.forEach(Runnable::run);
        assertEquals("abc", order.toString());
    }

    @Test public void acceptsLegacyAliasesAndTheConfiguredZeroBasedSlots() throws Exception {
        YamlConfiguration values = bundled();
        assertEquals(54, values.getInt("MCMMOInventory.Size"));
        assertEquals(39, values.getInt("Toggles.AbilityNotify.Slot"));
        assertEquals(41, values.getInt("Toggles.AbilityUse.Slot"));
        assertEquals(9, values.getConfigurationSection("Skills").getKeys(false).size());
        String[] skills = {"Mining", "WoodCutting", "Herbalism", "Fishing", "Excavation", "Acrobatics",
                "Taming", "Repair", "Alchemy"};
        int[] slots = {10, 11, 12, 13, 14, 15, 16, 20, 24};
        for (int i = 0; i < skills.length; i++) {
            assertEquals(skills[i], slots[i], values.getInt("Skills." + skills[i] + ".Slot"));
        }
        new CreditMenu(null, values, null);
        values.set("Skills.Mining.Slot", 0);
        values.set("Toggles.AbilityUse.Slot", 53);
        values.set("Skills.Mining.Lore", Collections.emptyList());
        new CreditMenu(null, values, null);
    }

    @Test public void badLayoutsIdentifyTheirSetting() throws Exception {
        reject("MCMMOInventory.Size", 55);
        reject("MCMMOInventory.Size", 52);
        reject("MCMMOInventory.DummyItem.Glow", "maybe");
        reject("MCMMOInventory.DummyItem.Type", "AIR");
        reject("Toggles.AbilityNotify.Slot", 10);
        reject("LockedSkills.Lore", "not a list");
        reject("LockedSkills", false);
        reject("Skills.Mining.Slot", 54);
        reject("Skills.Mining.Slot", -1);
        reject("Skills.Mining.Slot", 11);
        reject("Skills.Mining.Item", "INVALID_MATERIAL");
        reject("Skills.Mining.Lore", "not a list");
        reject("Skills.Smelting", Collections.emptyMap());
    }

    private static void reject(String path, Object value) throws Exception {
        YamlConfiguration config = bundled();
        config.set(path, value);
        try {
            new CreditMenu(null, config, null);
            fail("Accepted " + path);
        }
        catch (IllegalArgumentException invalid) {
            assertTrue(invalid.getMessage(), invalid.getMessage().contains(path));
        }
    }

    @Test public void normalLoreKeepsStatsAndRemovesLegacyPrices() {
        List<String> original = Arrays.asList("&f/stats", "%level% of %cap%", "", "%credits% credits",
                "&f&lClick to &a&l&nRedeem", "&7Price: &f%price%");
        List<String> unlocked = CreditMenu.skillLore(original, 22, 2000, 9L, true, 25000);
        assertEquals(Arrays.asList("&f/stats", "22 of 2000", "", "9 credits", "&f&lClick to &a&l&nRedeem"), unlocked);
        assertTrue(CreditMenu.skillLore(Collections.emptyList(), 0, 0, 0, true, 0).isEmpty());
    }

    @Test public void lockedLoreShowsTheSelectedSkillsPriceAndIsNeverMutated() throws Exception {
        List<String> source = bundled().getStringList("LockedSkills.Lore");
        List<String> mining = CreditMenu.skillLore(source, 22, 2000, 9L, false, 25000);
        List<String> other = CreditMenu.skillLore(source, 0, 100, 51L, false, 3750);
        assertEquals(Arrays.asList("", "&6&lStatus: &cLocked", "", "&8&m--------------------",
                "&7Price: &f$25,000", "&8&m--------------------", "&f&lClick to &a&l&nBuy"), mining);
        assertEquals("&7Price: &f$3,750", other.get(4));
        assertEquals("&7Price: &f%price%", source.get(4));
    }

    @Test public void noSaleKeepsTheLockedStatusWithoutAPriceOrBuyAction() throws Exception {
        List<String> source = bundled().getStringList("LockedSkills.Lore");
        List<String> unavailable = CreditMenu.skillLore(source, 22, 2000, 9L, false, 0);
        assertEquals(Arrays.asList("", "&6&lStatus: &cLocked", "", "&8&m--------------------"), unavailable);
        assertFalse(unavailable.toString().contains("Buy"));
        assertFalse(unavailable.toString().contains("Price"));
        assertTrue(CreditMenu.skillLore(Collections.emptyList(), 0, 0, 0, false, 1).isEmpty());
    }

    @Test public void unlockedIconsShowGoldLevelLabelsAndLiveCredits() throws Exception {
        YamlConfiguration config = bundled();
        assertEquals(9, config.getConfigurationSection("Skills").getKeys(false).size());
        for (String skill : config.getConfigurationSection("Skills").getKeys(false)) {
            List<String> lore = config.getStringList("Skills." + skill + ".Lore");
            List<String> actual = CreditMenu.skillLore(lore, 22, 2000, 37, true, 0);
            assertEquals(skill, 10, actual.size());
            assertEquals(skill, "&6&lLevel: &f/stats", actual.get(3));
            assertEquals("&7Credits: &f37", actual.get(6));
            assertEquals(skill, "&7Level: &f22/2000", actual.get(7));
            assertEquals(skill, "&7Level: &f0/750", CreditMenu.skillLore(lore, 0, 750, 0, true, 0).get(7));
            assertEquals(skill, "&7Level: &f750/750", CreditMenu.skillLore(lore, 750, 750, 12, true, 0).get(7));
            assertEquals("&f&lClick to &a&l&nRedeem", actual.get(9));
            assertFalse(actual.toString().contains("Locked"));
            assertFalse(actual.toString().contains("Price"));
        }
    }

    @Test public void onlyDirectPicksCanActivateButtons() {
        assertTrue(CreditMenu.selectable(ClickType.LEFT, InventoryAction.PICKUP_ALL));
        assertTrue(CreditMenu.selectable(ClickType.RIGHT, InventoryAction.PICKUP_HALF));
        for (ClickType click : ClickType.values()) {
            if (click == ClickType.LEFT || click == ClickType.RIGHT) continue;
            for (InventoryAction action : InventoryAction.values()) {
                assertFalse(click.name(), CreditMenu.selectable(click, action));
            }
        }
        for (InventoryAction action : InventoryAction.values()) {
            if (action == InventoryAction.PICKUP_ALL || action == InventoryAction.PICKUP_HALF) continue;
            assertFalse(action.name(), CreditMenu.selectable(ClickType.LEFT, action));
        }
    }
}
