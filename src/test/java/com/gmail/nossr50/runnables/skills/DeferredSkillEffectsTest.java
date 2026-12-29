package com.gmail.nossr50.runnables.skills;

import java.lang.reflect.Proxy;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.Test;

import com.gmail.nossr50.util.skills.CombatUtils;

import static org.junit.Assert.*;

public class DeferredSkillEffectsTest {
    @Test public void brewSpeedUsesListenerEditsAndRejectsNonProgressingValues() {
        assertEquals(3.5, AlchemyBrewTask.eventSpeed(false, 3.5), 0);
        assertEquals(1, AlchemyBrewTask.eventSpeed(true, 3.5), 0);
        for (double bad : new double[]{0, -4, Double.NaN, Double.MIN_VALUE, Double.POSITIVE_INFINITY}) {
            assertEquals(1, AlchemyBrewTask.eventSpeed(false, bad), 0);
        }
    }

    @Test public void cancelledOrOverlappingDamageCannotAwardExtraXp() {
        LivingEntity mob = mob(1, () -> {});
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(mob, mob, DamageCause.ENTITY_ATTACK, 3);
        assertEquals(3, AwardCombatXpTask.damageDealt(20, 10, event), 0);
        assertEquals(2, AwardCombatXpTask.damageDealt(2, -1, event), 0);
        assertEquals(0, AwardCombatXpTask.damageDealt(2, 5, event), 0);
        assertEquals(0, AwardCombatXpTask.damageDealt(20, Double.NaN, event), 0);
        event.setCancelled(true);
        assertEquals(0, AwardCombatXpTask.damageDealt(20, 10, event), 0);
    }

    @Test public void zeroBaseAndNonFiniteDamageCannotCorruptAnEvent() {
        LivingEntity mob = mob(1, () -> {});
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(mob, mob, DamageCause.ENTITY_ATTACK, 0);
        CombatUtils.applyScaledModifiers(0, 12, event);
        assertEquals(0, event.getFinalDamage(), 0);
        CombatUtils.applyScaledModifiers(4, Double.POSITIVE_INFINITY, event);
        assertEquals(0, event.getFinalDamage(), 0);
    }

    @Test public void nestedRemovalDuringBleedProcessingCannotBreakTheTimer() {
        LivingEntity other = mob(2, () -> {});
        LivingEntity first = mob(1, () -> BleedTimerTask.remove(other));
        BleedTimerTask.add(first, 0);
        assertFalse(BleedTimerTask.isBleeding(first));
        BleedTimerTask.add(first, 2);
        BleedTimerTask.add(other, 3);
        new BleedTimerTask().run();
        assertFalse(BleedTimerTask.isBleeding(first));
        assertFalse(BleedTimerTask.isBleeding(other));
    }

    @Test public void replantingDoesNotForceLoadChunksOrOverwriteReplacementBlocks() {
        assertEquals(1, replants(true, Material.AIR));
        assertEquals(0, replants(false, Material.AIR));
        assertEquals(0, replants(true, Material.ENDER_CHEST));
        assertEquals(0, replants(true, Material.WATER));
        assertEquals(0, replants(true, Material.CROPS));
    }

    private static LivingEntity mob(int id, Runnable onCheck) {
        return (LivingEntity) Proxy.newProxyInstance(LivingEntity.class.getClassLoader(),
                new Class<?>[]{LivingEntity.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "isValid": onCheck.run(); return false;
                        case "hashCode": return id;
                        case "getUniqueId": return new UUID(0, id);
                        case "equals": return proxy == args[0];
                        default: throw new AssertionError(method.getName());
                    }
                });
    }

    private static int replants(boolean loaded, Material liveType) {
        AtomicInteger calls = new AtomicInteger();
        World world = (World) Proxy.newProxyInstance(World.class.getClassLoader(),
                new Class<?>[]{World.class}, (obj, method, args) -> {
                    assertEquals("isChunkLoaded", method.getName());
                    assertEquals(-2, args[0]);
                    assertEquals(2, args[1]);
                    return loaded;
                });
        Block block = (Block) Proxy.newProxyInstance(Block.class.getClassLoader(),
                new Class<?>[]{Block.class}, (obj, method, args) -> {
                    assertEquals("getType", method.getName());
                    return liveType;
                });
        BlockState state = (BlockState) Proxy.newProxyInstance(BlockState.class.getClassLoader(),
                new Class<?>[]{BlockState.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getX": return -17;
                        case "getZ": return 32;
                        case "getWorld": return world;
                        case "getBlock": assertTrue(loaded); return block;
                        case "update": calls.incrementAndGet(); return true;
                        default: throw new AssertionError(method.getName());
                    }
                });
        new HerbalismBlockUpdaterTask(state).run();
        return calls.get();
    }
}
