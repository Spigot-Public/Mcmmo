package com.gmail.nossr50;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.config.GameConfiguration;
import com.gmail.nossr50.database.DatabaseManager;
import com.gmail.nossr50.database.DatabaseManagerFactory;
import com.gmail.nossr50.database.LegacyDataMigration;
import com.gmail.nossr50.lifecycle.PluginTasks;
import com.gmail.nossr50.lifecycle.ServerBindings;
import com.gmail.nossr50.lifecycle.Shutdown;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.skills.heads.HeadRewards;
import com.gmail.nossr50.skills.repair.repairables.RepairableManager;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableManager;
import com.gmail.nossr50.util.LogFilter;
import com.gmail.nossr50.util.ModManager;
import com.gmail.nossr50.util.VaultEconomy;
import com.gmail.nossr50.util.blockmeta.chunkmeta.ChunkManager;
import com.gmail.nossr50.util.blockmeta.chunkmeta.ChunkManagerFactory;
import com.gmail.nossr50.util.commands.CommandRegistrationManager;
import com.gmail.nossr50.util.experience.FormulaManager;
import com.gmail.nossr50.util.upgrade.UpgradeManager;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Binary compatibility for integrations that use the original singleton and
 * static methods. The Bukkit entry point is {@link com.gmail.nossr50.plugin.MCMMO}.
 */
public class mcMMO extends JavaPlugin {
    /* Managers */
    private static ChunkManager       placeStore;
    private static RepairableManager  repairableManager;
    private static SalvageableManager salvageableManager;
    private final VaultEconomy economy = new VaultEconomy(this);
    private static ModManager         modManager;
    private static DatabaseManager    databaseManager;
    private static FormulaManager     formulaManager;
    private static UpgradeManager     upgradeManager;

    /* File Paths */
    private static String mainDirectory;
    private static String usersFile;
    private static String modDirectory;

    public static mcMMO p;

    // Jar Stuff
    public static File mcmmo;

    // Update Check
    private volatile boolean updateAvailable;

    /* Plugin Checks */
    private static boolean healthBarPluginEnabled;

    // Config Validation Check
    public boolean noErrorsInConfigFiles = true;

    // XP Event Check
    private boolean xpEventEnabled;

    /* External plugins use these exact, case-sensitive metadata keys. */
    public final static String entityMetadataKey   = "mcMMO: Spawned Entity";
    public final static String blockMetadataKey    = "mcMMO: Piston Tracking";
    public final static String furnaceMetadataKey  = "mcMMO: Tracked Furnace";
    public final static String tntMetadataKey      = "mcMMO: Tracked TNT";
    public final static String tntsafeMetadataKey  = "mcMMO: Safe TNT";
    public final static String customNameKey       = "mcMMO: Custom Name";
    public final static String customVisibleKey    = "mcMMO: Name Visibility";
    public final static String infiniteArrowKey    = "mcMMO: Infinite Arrow";
    public final static String bowForceKey         = "mcMMO: Bow Force";
    public final static String arrowDistanceKey    = "mcMMO: Arrow Distance";
    public final static String customDamageKey     = "mcMMO: Custom Damage";
    public final static String disarmedItemKey     = "mcMMO: Disarmed Item";
    public final static String playerDataKey       = "mcMMO: Player Data";
    public final static String greenThumbDataKey   = "mcMMO: Green Thumb";
    public final static String databaseCommandKey  = "mcMMO: Processing Database Command";
    public final static String bredMetadataKey     = "mcMMO: Bred Animal";

    public static FixedMetadataValue metadataValue;
    private HeadRewards headRewards;

    /**
     * Things to be run when the plugin is enabled.
     */
    @Override
    public void onEnable() {
        try {
            p = this;
            getLogger().setFilter(new LogFilter(this));
            LocaleLoader.initialize(this);
            metadataValue = new FixedMetadataValue(this, true);

            PluginManager pluginManager = getServer().getPluginManager();
            healthBarPluginEnabled = pluginManager.getPlugin("HealthBar") != null;

            upgradeManager = new UpgradeManager();

            setupFilePaths();

            modManager = new ModManager();

            GameConfiguration configuration = new GameConfiguration(this, modManager);
            repairableManager = configuration.repairs();
            salvageableManager = configuration.salvage();

            if (!noErrorsInConfigFiles) {
                if (isEnabled()) {
                    pluginManager.disablePlugin(this);
                }
                return;
            }

            if (getServer().getName().equals("Cauldron") || getServer().getName().equals("MCPC+")) {
                GameConfiguration.checkModConfigs(this);
            }

            ServerBindings bindings = new ServerBindings(this);
            bindings.reportIntegrations(healthBarPluginEnabled);

            LegacyDataMigration.migrate(getDataFolder().toPath(), getLogger()::info);
            formulaManager = new FormulaManager();
            databaseManager = DatabaseManagerFactory.getDatabaseManager();

            placeStore = ChunkManagerFactory.getChunkManager();
            headRewards = bindings.register();
            CommandRegistrationManager.registerCommands();
            PluginTasks.start(this);
            debug("Version " + getDescription().getVersion() + " is enabled!");
        }
        catch (Throwable t) {
            getLogger().log(java.util.logging.Level.SEVERE, LocaleLoader.getString("Console.Plugin.EnableFailed"), t);
            if (t instanceof ExceptionInInitializerError) {
                getLogger().info(LocaleLoader.getString("Console.Plugin.JarWarning"));
            }

            getServer().getPluginManager().disablePlugin(this);
        }
    }

    /**
     * Things to be run when the plugin is disabled.
     */
    @Override
    public void onDisable() {
        new Shutdown(this).stop(headRewards);
        headRewards = null;
    }

    public static String getMainDirectory() {
        return mainDirectory;
    }

    /** @deprecated Local data now lives in the main plugin directory. */
    @Deprecated
    public static String getFlatFileDirectory() {
        return getMainDirectory();
    }

    public static String getUsersFilePath() {
        return usersFile;
    }

    public static String getModDirectory() {
        return modDirectory;
    }

    public boolean isUpdateAvailable() {
        return updateAvailable;
    }

    public void setUpdateAvailable(boolean available) {
        this.updateAvailable = available;
    }

    public boolean isXPEventEnabled() {
        return xpEventEnabled;
    }

    public void setXPEventEnabled(boolean enabled) {
        this.xpEventEnabled = enabled;
    }

    public void toggleXpEventEnabled() {
        xpEventEnabled = !xpEventEnabled;
    }

    public void debug(String message) {
        getLogger().info("[Debug] " + message);
    }

    public static FormulaManager getFormulaManager() {
        return formulaManager;
    }

    public static ChunkManager getPlaceStore() {
        return placeStore;
    }

    public static RepairableManager getRepairableManager() {
        return repairableManager;
    }

    public static SalvageableManager getSalvageableManager() {
        return salvageableManager;
    }

    public VaultEconomy getEconomy() {
        return economy;
    }

    public static DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public static ModManager getModManager() {
        return modManager;
    }

    public static UpgradeManager getUpgradeManager() {
        return upgradeManager;
    }

    @Deprecated
    public static void setDatabaseManager(DatabaseManager databaseManager) {
        mcMMO.databaseManager = databaseManager;
    }

    public static boolean isHealthBarPluginEnabled() {
        return healthBarPluginEnabled;
    }

    /**
     * Setup the various storage file paths
     */
    private void setupFilePaths() {
        mcmmo = getFile();
        mainDirectory = getDataFolder().getPath() + File.separator;
        usersFile = mainDirectory + "mcmmo.users";
        modDirectory = mainDirectory + "mods" + File.separator;
        fixFilePaths();
    }

    private void fixFilePaths() {
        Path root = getDataFolder().toPath();
        migratePath(root, "ModConfigs", "mods");
        Path mods = root.resolve("mods");
        if (!Files.isDirectory(mods, LinkOption.NOFOLLOW_LINKS)) return;
        for (String name : new String[] {"armor", "blocks", "entities", "tools"}) {
            migratePath(mods, name + ".yml", name + ".default.yml");
        }
    }

    // File.renameTo can overwrite a server owner's existing default on Unix.
    private void migratePath(Path folder, String from, String to) {
        Path source = folder.resolve(from);
        if (Files.notExists(source, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            Files.move(source, folder.resolve(to));
        } catch (IOException e) {
            getLogger().warning(LocaleLoader.getString("Console.Config.RenameFailed", from, to));
        }
    }
}
