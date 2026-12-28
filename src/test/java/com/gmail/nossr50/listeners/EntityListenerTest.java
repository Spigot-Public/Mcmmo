package com.gmail.nossr50.listeners;

import java.lang.reflect.Proxy;
import java.util.UUID;

import org.bukkit.entity.AnimalTamer;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.Player;
import org.bukkit.entity.Wolf;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.junit.Test;

import com.gmail.nossr50.util.skills.CombatUtils;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class EntityListenerTest {
    private final EntityListener listener = new EntityListener(null);

    @Test public void onlyOwnTamedPetsAreExcludedFromCombatAbilities() {
        UUID id = UUID.randomUUID();
        Player player = player(id);
        assertTrue(CombatUtils.isFriendlyPet(player, wolf(true, player(id))));
        assertFalse(CombatUtils.isFriendlyPet(player, wolf(true, player(UUID.randomUUID()))));
        assertFalse(CombatUtils.isFriendlyPet(player, wolf(true, null)));
        assertFalse(CombatUtils.isFriendlyPet(player, wolf(false, null)));
    }

    @Test public void wolfCannotAttackItsOwnerEvenWhenDamageIsAbsorbed() {
        Player owner = player(UUID.randomUUID());
        EntityDamageByEntityEvent hit = new EntityDamageByEntityEvent(
                wolf(true, owner), owner, DamageCause.ENTITY_ATTACK, 0D);
        listener.onEntityDamageByEntity(hit);
        assertTrue(hit.isCancelled());
    }

    @Test public void zeroDamageRodHitDoesNotQueryShooterOrCancelHit() {
        FishHook hook = (FishHook) Proxy.newProxyInstance(FishHook.class.getClassLoader(),
                new Class<?>[]{FishHook.class}, (proxy, method, args) -> {
                    throw new AssertionError(method.getName());
                });
        EntityDamageByEntityEvent hit = new EntityDamageByEntityEvent(
                hook, player(UUID.randomUUID()), DamageCause.PROJECTILE, 0D);
        listener.onEntityDamageByEntity(hit);
        assertFalse(hit.isCancelled());
    }

    private static Player player(UUID id) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(),
                new Class<?>[]{Player.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getUniqueId": return id;
                        case "isOnline": return true;
                        case "equals": return proxy == args[0];
                        default: throw new AssertionError(method.getName());
                    }
                });
    }

    private static Wolf wolf(boolean tamed, AnimalTamer owner) {
        return (Wolf) Proxy.newProxyInstance(Wolf.class.getClassLoader(),
                new Class<?>[]{Wolf.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "isTamed": return tamed;
                        case "getOwner": return owner;
                        default: throw new AssertionError(method.getName());
                    }
                });
    }
}
