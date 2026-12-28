package com.gmail.nossr50.datatypes.player;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class ReconnectCooldownsTest {
    private static final int START = 1700000000;
    private final UUID id = UUID.randomUUID();
    private int now = START;
    private final Clock clock = new Clock() {
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { throw new UnsupportedOperationException(); }
        @Override public Instant instant() { return Instant.ofEpochSecond(now); }
    };
    private final ReconnectCooldowns timers = new ReconnectCooldowns(120, 240, 60, clock);

    @Test public void reconnectRestoresOnlyTheMatchingUuidAndOnlyOnce() {
        timers.save(id, START - 15, START - 120, START - 20);
        now += 10;
        assertSame(ReconnectCooldowns.Times.NONE, timers.restore(UUID.randomUUID()));
        ReconnectCooldowns.Times times = timers.restore(UUID.fromString(id.toString()));
        assertEquals(START - 15, times.party);
        assertEquals(START - 120, times.wing);
        assertEquals(START - 20, times.hurt);
        assertSame(ReconnectCooldowns.Times.NONE, timers.restore(id));
    }

    @Test public void repeatedReconnectsDoNotRestartOrExtendAnyTimer() {
        timers.save(id, START, START, START);
        now += 60;
        ReconnectCooldowns.Times first = timers.restore(id);
        assertEquals(0, first.hurt);
        assertEquals(START, first.party);
        assertEquals(START, first.wing);
        timers.save(id, first.party, first.wing, first.hurt);
        now += 60;
        ReconnectCooldowns.Times second = timers.restore(id);
        assertEquals(0, second.party);
        assertEquals(START, second.wing);
        timers.save(id, second.party, second.wing, second.hurt);
        now += 120;
        assertSame(ReconnectCooldowns.Times.NONE, timers.restore(id));
    }

    @Test public void noExpiredDisabledOrClearedTimersSurvive() {
        timers.save(id, START - 120, START - 241, START - 61);
        assertSame(ReconnectCooldowns.Times.NONE, timers.restore(id));
        timers.save(id, START, START, START);
        timers.save(id, 0, 0, 0);
        assertSame(ReconnectCooldowns.Times.NONE, timers.restore(id));
        ReconnectCooldowns disabled = new ReconnectCooldowns(0, 0, 0, clock);
        disabled.save(id, START, START, START);
        assertSame(ReconnectCooldowns.Times.NONE, disabled.restore(id));
    }

    @Test public void longerInjuryRestrictionSurvivesBothItemCooldowns() {
        ReconnectCooldowns injury = new ReconnectCooldowns(15, 0, 180, clock);
        injury.save(id, START, START, START);
        now += 150;
        ReconnectCooldowns.Times times = injury.restore(id);
        assertEquals(0, times.party);
        assertEquals(0, times.wing);
        assertEquals(START, times.hurt);
    }
}
