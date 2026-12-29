package com.gmail.nossr50.skills.archery;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.bukkit.entity.LivingEntity;
import org.junit.Test;

import static org.junit.Assert.*;

public class ArrowTrackerTest {
    private final List<Runnable> sweeps = new ArrayList<>();
    private final ArrowTracker tracker = new ArrowTracker(sweeps::add);

    @Test public void equalUuidValuesRetrieveExactlyOnceAndEntityIdReuseIsSafe() {
        LivingEntity first = target(UUID.randomUUID(), true);
        LivingEntity other = target(UUID.randomUUID(), true);
        tracker.record(first);
        tracker.record(first);
        tracker.record(other);
        assertEquals(2, tracker.take(first.getUniqueId()));
        assertEquals(0, tracker.take(first.getUniqueId()));
        assertEquals(1, tracker.take(other.getUniqueId()));
        assertEquals(1, sweeps.size());
    }

    @Test public void oneLazySweepExpiresInvalidTargetsAndStopsWhenEmpty() {
        LivingEntity live = target(UUID.randomUUID(), true);
        LivingEntity expired = target(UUID.randomUUID(), false);
        tracker.record(live);
        for (int i = 0; i < 1000; ++i) tracker.record(expired);
        assertEquals(1, sweeps.size());
        sweeps.remove(0).run();
        assertEquals(0, tracker.take(expired.getUniqueId()));
        assertEquals(1, tracker.take(live.getUniqueId()));
        sweeps.remove(0).run();
        assertTrue(sweeps.isEmpty());
        tracker.record(live);
        assertEquals(1, sweeps.size());
    }

    private static LivingEntity target(UUID id, boolean valid) {
        return (LivingEntity) Proxy.newProxyInstance(LivingEntity.class.getClassLoader(),
                new Class<?>[]{LivingEntity.class}, (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getUniqueId": return new UUID(id.getMostSignificantBits(), id.getLeastSignificantBits());
                        case "isValid": return valid;
                        case "getEntityId": return 1;
                        default: throw new AssertionError(method.getName());
                    }
                });
    }
}
