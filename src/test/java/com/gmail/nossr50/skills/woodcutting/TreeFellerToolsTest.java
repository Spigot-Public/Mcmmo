package com.gmail.nossr50.skills.woodcutting;

import java.lang.reflect.Proxy;

import org.bukkit.Material;
import org.bukkit.block.BlockState;
import org.bukkit.inventory.ItemStack;
import org.junit.Test;

import com.gmail.nossr50.datatypes.skills.AbilityType;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.datatypes.skills.ToolType;
import com.gmail.nossr50.util.ItemUtils;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class TreeFellerToolsTest {
    @Test public void everyVanillaAxeRemainsARepairableWoodcuttingTool() {
        assertSame(ToolType.AXE, SkillType.WOODCUTTING.getTool());
        for (Material type : new Material[] { Material.WOOD_AXE, Material.STONE_AXE,
                Material.IRON_AXE, Material.GOLD_AXE, Material.DIAMOND_AXE }) {
            ItemStack tool = new ItemStack(type);
            assertTrue(type.name(), SkillType.WOODCUTTING.getTool().inHand(tool));
            assertTrue(type.name(), ItemUtils.isMinecraftTool(tool));
        }
    }

    @Test public void treeFellerStillRecognizesBothLogTypes() {
        assertSame(SkillType.WOODCUTTING, SkillType.byAbility(AbilityType.TREE_FELLER));
        for (Material type : new Material[] { Material.LOG, Material.LOG_2 }) {
            BlockState log = (BlockState) Proxy.newProxyInstance(BlockState.class.getClassLoader(),
                    new Class<?>[]{BlockState.class}, (proxy, method, args) -> {
                        if ("getType".equals(method.getName())) return type;
                        throw new AssertionError(method.getName());
                    });
            assertTrue(type.name(), SkillType.WOODCUTTING.getAbility().blockCheck(log));
        }
    }
}
