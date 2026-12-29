package com.gmail.nossr50.skills.alchemy;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BrewingSpeedTest {
    @Test public void equalThresholdsDoNotProduceANaNAtTheUnlockLevel() {
        assertEquals(1, AlchemyManager.brewSpeed(99, false, 100, 100, 1, 4), 0);
        assertEquals(4, AlchemyManager.brewSpeed(100, false, 100, 100, 1, 4), 0);
        assertEquals(4, AlchemyManager.brewSpeed(200, false, 100, 100, 1, 4), 0);
    }

    @Test public void standardCurveCapAndLuckyModifierAreUnchanged() {
        assertEquals(1, AlchemyManager.brewSpeed(100, false, 100, 1000, 1, 4), 0);
        assertEquals(2.5, AlchemyManager.brewSpeed(550, false, 100, 1000, 1, 4), 0);
        assertEquals(4, AlchemyManager.brewSpeed(5000, false, 100, 1000, 1, 4), 0);
        assertEquals(4, AlchemyManager.brewSpeed(700, true, 100, 1000, 1, 4), 0);
    }
}
