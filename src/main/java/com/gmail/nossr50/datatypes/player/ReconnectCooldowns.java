package com.gmail.nossr50.datatypes.player;

import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.gmail.nossr50.config.Config;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;

/** Disconnected players retain their original timestamps, never a Player. */
final class ReconnectCooldowns {
    static final class Times {
        static final Times NONE = new Times(0, 0);
        final int wing, hurt;

        Times(int wing, int hurt) {
            this.wing = wing;
            this.hurt = hurt;
        }
    }

    private static ReconnectCooldowns instance;
    private final Cache<UUID, Times> offline;
    private final int wingSeconds, hurtSeconds;
    private final Clock clock;

    // Called only from the synchronous join and quit paths.
    static ReconnectCooldowns current() {
        if (instance == null) {
            Config config = Config.getInstance();
            boolean wings = config.getChimaeraEnabled();
            instance = new ReconnectCooldowns(wings ? config.getChimaeraCooldown() : 0,
                    wings ? config.getChimaeraRecentlyHurtCooldown() : 0, Clock.systemUTC());
        }
        return instance;
    }

    ReconnectCooldowns(int wingSeconds, int hurtSeconds, Clock clock) {
        this.wingSeconds = wingSeconds;
        this.hurtSeconds = hurtSeconds;
        this.clock = clock;
        int lifetime = Math.max(0, Math.max(wingSeconds, hurtSeconds));
        offline = CacheBuilder.newBuilder().expireAfterWrite(lifetime, TimeUnit.SECONDS).build();
    }

    void save(UUID id, int wing, int hurt) {
        Times times = active(wing, hurt);
        if (times == Times.NONE) {
            offline.invalidate(id);
        } else {
            offline.put(id, times);
        }
    }

    Times restore(UUID id) {
        Times times = offline.asMap().remove(id);
        return times == null ? Times.NONE : active(times.wing, times.hurt);
    }

    // Normal command checks still apply any cooldown-reduction perks on use.
    private Times active(int wing, int hurt) {
        long now = clock.instant().getEpochSecond();
        if (wingSeconds <= 0 || now - wing >= wingSeconds) wing = 0;
        if (hurtSeconds <= 0 || now - hurt >= hurtSeconds) hurt = 0;
        return wing == 0 && hurt == 0 ? Times.NONE : new Times(wing, hurt);
    }
}
