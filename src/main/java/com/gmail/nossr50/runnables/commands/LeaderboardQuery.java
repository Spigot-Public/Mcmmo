package com.gmail.nossr50.runnables.commands;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.scheduler.BukkitRunnable;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.util.commands.CommandUtils;
import com.gmail.nossr50.util.player.UserManager;

/** One request owns the shared /mctop and /mcrank cooldown. Bukkit metadata is
 * accessed only on the server thread. Stale results must not unlock a newer query. */
public abstract class LeaderboardQuery extends BukkitRunnable {
    protected final CommandSender sender;
    protected final boolean useBoard;
    protected final boolean useChat;
    private boolean ownsSlot;

    protected LeaderboardQuery(CommandSender sender, boolean useBoard, boolean useChat) {
        if (sender == null || !(useBoard || useChat) || (useBoard && !(sender instanceof Player))) {
            throw new IllegalArgumentException("Invalid leaderboard recipient or display mode");
        }
        this.sender = sender;
        this.useBoard = useBoard;
        this.useChat = useChat;
    }

    public final void submit() {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            McMMOPlayer user = CommandUtils.loadedPlayer(sender, player);
            if (user == null) return;
            long cooldown = Math.max(Config.getInstance().getDatabasePlayerCooldown(), 1750);
            if (user.getDatabaseATS() + cooldown > System.currentTimeMillis()) {
                sender.sendMessage(LocaleLoader.getString("Commands.Database.Cooldown"));
                return;
            }
            for (MetadataValue slot : player.getMetadata(MCMMO.databaseCommandKey)) {
                if (slot.getOwningPlugin() != MCMMO.p) continue;
                if (slot.value() instanceof LeaderboardQuery && ((LeaderboardQuery) slot.value()).sender == player) {
                    sender.sendMessage(LocaleLoader.getString("Commands.Database.Processing"));
                    return;
                }
            }

            player.setMetadata(MCMMO.databaseCommandKey, new FixedMetadataValue(MCMMO.p, this));
            ownsSlot = true;
            user.actualizeDatabaseATS();
        }
        try {
            runTaskAsynchronously(MCMMO.p);
        } catch (RuntimeException failure) {
            release();
            throw failure;
        }
    }

    protected abstract Runnable readResults();

    @Override
    public void run() {
        Runnable display = null;
        try {
            display = readResults();
        } finally {
            // Even a failed query needs its main-thread cleanup. Bukkit logs the original exception.
            final Runnable result = display;
            if (MCMMO.p.isEnabled()) {
                MCMMO.p.getServer().getScheduler().runTaskLater(MCMMO.p, () -> finish(result), 1L);
            }
        }
    }

    private void finish(Runnable display) {
        if (!release() || display == null) return;
        if (sender instanceof Player) {
            Player player = (Player) sender;
            if (!player.isOnline() || UserManager.getPlayerIfLoaded(player) == null) return;
        }
        display.run();
    }

    private boolean release() {
        if (!ownsSlot) return true;
        Player player = (Player) sender;
        for (MetadataValue slot : player.getMetadata(MCMMO.databaseCommandKey)) {
            if (slot.getOwningPlugin() == MCMMO.p && slot.value() == this) {
                player.removeMetadata(MCMMO.databaseCommandKey, MCMMO.p);
                ownsSlot = false;
                return true;
            }
        }
        return false;
    }
}
