package com.gmail.nossr50.plugin;

import com.gmail.nossr50.database.PluginDirectory;
import com.gmail.nossr50.mcMMO;
import java.io.IOException;
import java.util.logging.Level;

/**
 * Bukkit entry point. The original base type and static accessors are part of
 * the binary API used by existing tools, so the entry point remains a subtype.
 */
public final class MCMMO extends mcMMO {
    private boolean directoryReady;

    @Override
    public void onEnable() {
        try {
            PluginDirectory.migrate(getDataFolder().toPath());
        } catch (IOException | RuntimeException failure) {
            getLogger().log(Level.SEVERE, "Cannot safely open the MCMMO data folder. " + failure.getMessage(), failure);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        directoryReady = true;
        super.onEnable();
    }

    @Override
    public void onDisable() {
        if (directoryReady) {
            directoryReady = false;
            super.onDisable();
        }
    }
}
