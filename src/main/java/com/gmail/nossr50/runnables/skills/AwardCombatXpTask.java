package com.gmail.nossr50.runnables.skills;

import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.datatypes.skills.XPGainReason;
import com.gmail.nossr50.util.player.UserManager;

public class AwardCombatXpTask extends BukkitRunnable {
    private final McMMOPlayer skillPlayer;
    private final double baseXp;
    private final SkillType skillType;
    private final LivingEntity target;
    private final XPGainReason xpGainReason;
    private final double baseHealth;
    private final EntityDamageEvent hit;

    public AwardCombatXpTask(McMMOPlayer skillPlayer, SkillType skillType, double baseXp, LivingEntity target, XPGainReason xpGainReason) {
        this(skillPlayer, skillType, baseXp, target, xpGainReason, null);
    }

    public AwardCombatXpTask(McMMOPlayer skillPlayer, SkillType skillType, double baseXp, LivingEntity target,
                             XPGainReason xpGainReason, EntityDamageEvent hit) {
        this.hit = hit;
        this.skillPlayer = skillPlayer;
        this.skillType = skillType;
        this.baseXp = baseXp;
        this.target = target;
        this.xpGainReason = xpGainReason;
        baseHealth = target.getHealth();
    }

    @Override
    public void run() {
        Player player = skillPlayer.getPlayer();
        if (!player.isOnline() || !UserManager.hasPlayerDataKey(player) || UserManager.getPlayer(player) != skillPlayer) {
            return;
        }

        double damage = damageDealt(baseHealth, target.getHealth(), hit);
        if (damage > 0) skillPlayer.beginXpGain(skillType, (int) (damage * baseXp), xpGainReason);
    }

    // Other damage may land before this task runs. Never credit more than
    // this hit, and recheck cancellation after later listeners have run.
    static double damageDealt(double before, double after, EntityDamageEvent hit) {
        if (!Double.isFinite(before) || !Double.isFinite(after)) return 0;
        double lost = Math.max(0, before - Math.max(0, after));
        if (hit == null) return lost;
        if (hit.isCancelled()) return 0;
        double damage = hit.getFinalDamage();
        return damage > 0 && Double.isFinite(damage) ? Math.min(lost, damage) : 0;
    }
}
