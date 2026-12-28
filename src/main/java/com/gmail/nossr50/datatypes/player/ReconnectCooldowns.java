package com.gmail.nossr50.datatypes.player;

import java.time.Clock;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import com.gmail.nossr50.config.Config;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;

/** Disconnected players retain their original timestamps, never a Player or pending request. */
final class ReconnectCooldowns {
    static final class Times {
        static final Times NONE = new Times(0, 0, 0);
        final int party, wing, hurt;

        Times(int party, int wing, int hurt) {
            this.party = party;
            this.wing = wing;
            this.hurt = hurt;
        }
    }

    private static ReconnectCooldowns instance;
    private final Cache<UUID, Times> offline;
    private final int partySeconds, wingSeconds, hurtSeconds;
    private final Clock clock;

    // Called only from the synchronous join and quit paths.
    static ReconnectCooldowns current() {
        if (instance == null) {
            Config config = Config.getInstance();
            boolean wings = config.getChimaeraEnabled();
            instance = new ReconnectCooldowns(config.getPTPCommandCooldown(),
                    wings ? config.getChimaeraCooldown() : 0,
                    Math.max(config.getPTPCommandRecentlyHurtCooldown(),
                            wings ? config.getChimaeraRecentlyHurtCooldown() : 0), Clock.systemUTC());
        }
        return instance;
    }

    ReconnectCooldowns(int partySeconds, int wingSeconds, int hurtSeconds, Clock clock) {
        this.partySeconds = partySeconds;
        this.wingSeconds = wingSeconds;
        this.hurtSeconds = hurtSeconds;
        this.clock = clock;
        int lifetime = Math.max(0, Math.max(partySeconds, Math.max(wingSeconds, hurtSeconds)));
        offline = CacheBuilder.newBuilder().expireAfterWrite(lifetime, TimeUnit.SECONDS).build();
    }

    void save(UUID id, int party, int wing, int hurt) {
        Times times = active(party, wing, hurt);
        if (times == Times.NONE) {
            offline.invalidate(id);
        } else {
            offline.put(id, times);
        }
    }

    Times restore(UUID id) {
        Times times = offline.asMap().remove(id);
        return times == null ? Times.NONE : active(times.party, times.wing, times.hurt);
    }

    // Normal command checks still apply any cooldown-reduction perks on use.
    private Times active(int party, int wing, int hurt) {
        long now = clock.instant().getEpochSecond();
        if (partySeconds <= 0 || now - party >= partySeconds) party = 0;
        if (wingSeconds <= 0 || now - wing >= wingSeconds) wing = 0;
        if (hurtSeconds <= 0 || now - hurt >= hurtSeconds) hurt = 0;
        return party == 0 && wing == 0 && hurt == 0 ? Times.NONE : new Times(party, wing, hurt);
    }
}
