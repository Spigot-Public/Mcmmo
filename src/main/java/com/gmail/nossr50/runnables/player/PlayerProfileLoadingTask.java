package com.gmail.nossr50.runnables.player;

import java.util.UUID;
import java.util.logging.Level;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import com.gmail.nossr50.runnables.database.DatabaseConversionTask;

import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.player.PlayerProfile;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.runnables.commands.McScoreboardKeepTask;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.scoreboards.ScoreboardManager;

/** Snapshot identity at join. Only the storage read runs on the database worker. */
public class PlayerProfileLoadingTask extends BukkitRunnable {
    private static final int MAX_TRIES = 5;
    private final Player player;
    private final String name;
    private final UUID uuid;
    private final int attempt;
    private final long generation;

    public PlayerProfileLoadingTask(Player player) {
        this(player, 1, UserManager.profileGeneration());
    }

    private PlayerProfileLoadingTask(Player player, int attempt, long generation) {
        this.player = player;
        this.name = player.getName();
        this.uuid = player.getUniqueId();
        this.attempt = attempt;
        this.generation = generation;
    }

    private boolean current() {
        return generation == UserManager.profileGeneration() && !DatabaseConversionTask.inProgress();
    }

    @Override
    public void run() {
        if (!current()) return;
        PlayerProfile profile;
        try {
            profile = MCMMO.getDatabaseManager().loadPlayerProfile(name, uuid, true);
        } catch (RuntimeException ex) {
            MCMMO.p.getLogger().log(Level.WARNING, ex.toString(), ex);
            profile = null;
        }
        final PlayerProfile result = profile;
        if (current() && MCMMO.p.isEnabled()) {
            MCMMO.p.getServer().getScheduler().runTask(MCMMO.p, () -> apply(result));
        }
    }

    private void apply(PlayerProfile profile) {
        if (!current()) return;
        Server server = MCMMO.p.getServer();
        if (!player.isOnline() || server.getPlayer(uuid) != player) {
            MCMMO.p.getLogger().info(LocaleLoader.getString("Console.Profile.LoggedOut", name));
            return;
        }
        // A delayed retry must never replace a profile that is already in use.
        if (UserManager.hasPlayerDataKey(player)) return;

        if (profile == null || !profile.isLoaded()
                || (profile.getUniqueId() != null && !uuid.equals(profile.getUniqueId()))) {
            retry(server);
            return;
        }

        McMMOPlayer tracked = new McMMOPlayer(player, profile);
        if (!MCMMO.p.isEnabled()) return;
        tracked.restoreCooldowns();
        UserManager.track(tracked);
        tracked.actualizeRespawnATS();
        ScoreboardManager.setupPlayer(player);

        if (Config.getInstance().getShowProfileLoadedMessage()) {
            player.sendMessage(LocaleLoader.getString("Profile.Loading.Success"));
        }
        if (Config.getInstance().getShowStatsAfterLogin()) {
            ScoreboardManager.enablePlayerStatsScoreboard(player);
            new McScoreboardKeepTask(player).runTaskLater(MCMMO.p, Misc.TICK_CONVERSION_FACTOR);
        }
    }

    private void retry(Server server) {
        if (attempt >= MAX_TRIES) {
            MCMMO.p.getLogger().severe(LocaleLoader.getString("Console.Profile.LoadFailed", name));
            server.broadcast(LocaleLoader.getString("Profile.Loading.AdminFailureNotice", name), Server.BROADCAST_CHANNEL_ADMINISTRATIVE);
            player.sendMessage(LocaleLoader.getString("Profile.Loading.Failure").split("\n"));
            return;
        }
        server.getScheduler().runTaskLater(MCMMO.p, () -> {
            if (current() && server.getPlayer(uuid) == player && !UserManager.hasPlayerDataKey(player)) {
                new PlayerProfileLoadingTask(player, attempt + 1, generation).runTaskAsynchronously(MCMMO.p);
            }
        }, 100L * attempt);
    }
}
