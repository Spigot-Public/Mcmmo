package com.gmail.nossr50.util.player;

import com.gmail.nossr50.runnables.player.PlayerProfileLoadingTask;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.plugin.Plugin;
import org.junit.Test;
import static org.junit.Assert.*;

public class UserManagerTest {
    private static Player player(MetadataValue... slots) {
        return (Player) Proxy.newProxyInstance(Player.class.getClassLoader(), new Class<?>[]{Player.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getMetadata")) return Arrays.asList(slots);
                    if (method.getName().equals("getName")) return "Player";
                    if (method.getName().equals("getUniqueId")) return new UUID(1, 2);
                    throw new AssertionError(method);
                });
    }

    @Test public void conversionInvalidatesPendingLoadsBeforeDatabaseAccess() {
        long join = UserManager.profileGeneration();
        PlayerProfileLoadingTask stale = new PlayerProfileLoadingTask(player());
        UserManager.invalidateProfileLoads();
        assertTrue(join != UserManager.profileGeneration());
        // No database or Bukkit instance exists here. A stale task must touch neither.
        stale.run();
    }

    @Test public void untrackedProfileIsNotAnIndexError() {
        assertNull(UserManager.getPlayerIfLoaded(null));
        assertNull(UserManager.getPlayer(player()));
        assertFalse(UserManager.hasPlayerDataKey(player()));
    }

    @Test public void foreignMetadataIsNotEvaluated() {
        Plugin foreign = (Plugin) Proxy.newProxyInstance(Plugin.class.getClassLoader(), new Class<?>[]{Plugin.class},
                (proxy, method, args) -> { throw new AssertionError(method); });
        MetadataValue slot = (MetadataValue) Proxy.newProxyInstance(MetadataValue.class.getClassLoader(),
                new Class<?>[]{MetadataValue.class}, (proxy, method, args) -> {
                    if (method.getName().equals("getOwningPlugin")) return foreign;
                    throw new AssertionError("Unexpected foreign metadata access: " + method);
                });
        assertNull(UserManager.getPlayerIfLoaded(player(slot)));
        assertFalse(UserManager.hasPlayerDataKey(player(slot)));
    }
}
