package com.gmail.nossr50.skills.taming;

import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.UUID;

import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.Test;

import com.gmail.nossr50.datatypes.skills.SecondaryAbility;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.runnables.skills.BleedTimerTask;
import com.gmail.nossr50.util.skills.CombatUtils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class TamingCombatTest {
    @Test public void onlyTamingRemainsInTheCombatCategory() {
        assertEquals(Collections.singletonList(SkillType.TAMING), SkillType.COMBAT_SKILLS);
    }

    @Test public void wolfAbilitiesRemainWithTamingAndGoreClearsOnDespawn() {
        assertSame(SkillType.TAMING, SkillType.bySecondaryAbility(SecondaryAbility.GORE));
        assertSame(SkillType.TAMING, SkillType.bySecondaryAbility(SecondaryAbility.PUMMEL));
        LivingEntity target = entity(LivingEntity.class, EntityType.ZOMBIE, null);
        Player owner = entity(Player.class, EntityType.PLAYER, null);
        try {
            BleedTimerTask.addGore(target, 2, owner);
            assertTrue(BleedTimerTask.isBleeding(target));
            new BleedTimerTask().run();
            assertFalse(BleedTimerTask.isBleeding(target));
        }
        finally {
            BleedTimerTask.remove(target);
        }
    }

    @Test public void ordinaryPlayerHitsDoNotInspectWeaponsOrChangeDamage() {
        Player attacker = entity(Player.class, EntityType.PLAYER, null);
        LivingEntity target = entity(LivingEntity.class, EntityType.ZOMBIE, null);
        assertVanillaDamage(attacker, attacker, target, DamageCause.ENTITY_ATTACK);
        assertVanillaDamage(entity(Arrow.class, EntityType.ARROW, attacker), attacker, target, DamageCause.PROJECTILE);
    }

    private static void assertVanillaDamage(Entity damager, Player attacker, LivingEntity target, DamageCause cause) {
        EntityDamageByEntityEvent event = new EntityDamageByEntityEvent(damager, target, cause, 4D);
        CombatUtils.processCombatAttack(event, attacker, target);
        assertEquals(4D, event.getFinalDamage(), 0D);
        assertFalse(event.isCancelled());
    }

    private static <T extends Entity> T entity(Class<T> type, EntityType entityType, Player shooter) {
        UUID id = UUID.randomUUID();
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type},
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getType": return entityType;
                        case "getShooter": return shooter;
                        case "getMetadata": return Collections.emptyList();
                        case "getUniqueId": return id;
                        case "hashCode": return id.hashCode();
                        case "equals": return proxy == args[0];
                        case "isValid": return false;
                        default: throw new AssertionError(method.getName());
                    }
                }));
    }
}
