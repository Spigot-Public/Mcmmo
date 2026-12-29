package com.gmail.nossr50.config;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.plugin.MCMMO;

public abstract class ConfigLoader {
    protected static final mcMMO plugin = MCMMO.p;
    protected String fileName;
    private File configFile;
    protected FileConfiguration config;

    public ConfigLoader(String relativePath, String fileName) {
        this.fileName = fileName;
        configFile = new File(plugin.getDataFolder(), relativePath + File.separator + fileName);
        loadFile();
    }

    public ConfigLoader(String fileName) {
        this.fileName = fileName;
        configFile = new File(plugin.getDataFolder(), fileName);
        loadFile();
    }

    protected void loadFile() {
        if (!configFile.exists()) {
            plugin.debug("Creating MCMMO " + fileName + " File...");

            try {
                plugin.saveResource(fileName, false); // Normal files
            }
            catch (IllegalArgumentException ex) {
                plugin.saveResource(configFile.getParentFile().getName() + File.separator + fileName, false); // Mod files
            }
        }
        else {
            plugin.debug("Loading MCMMO " + fileName + " File...");
        }

        // The static loadConfiguration helper returns an empty configuration on
        // failure. An updater would then replace the unreadable file with defaults.
        readConfig();
    }

    protected void readConfig() {
        config = new YamlConfiguration();
        try {
            config.load(configFile);
        }
        catch (IOException e) {
            throw new IllegalStateException("Cannot read " + configFile, e);
        }
        catch (InvalidConfigurationException e) {
            throw new IllegalStateException("Invalid YAML in " + configFile + ". " + e.getMessage(), e);
        }
    }

    protected final ConfigurationSection requireSection(String path) {
        ConfigurationSection section = config.getConfigurationSection(path);
        if (section == null) {
            throw new IllegalStateException("Invalid " + configFile + " at '" + path
                    + "'. Expected a YAML section. The file was left unchanged.");
        }
        return section;
    }

    protected abstract void loadKeys();

    protected boolean validateKeys() {
        return true;
    }

    protected boolean noErrorsInConfig(List<String> issues) {
        for (String issue : issues) {
            plugin.getLogger().warning(LocaleLoader.getString("Console.Config.Issue", issue));
        }

        return issues.isEmpty();
    }

    protected void validate() {
        if (validateKeys()) {
            plugin.debug("No errors found in " + fileName + "!");
        }
        else {
            plugin.getLogger().warning(LocaleLoader.getString("Console.Config.Disabled", fileName));
            plugin.getServer().getPluginManager().disablePlugin(plugin);
            plugin.noErrorsInConfigFiles = false;
        }
    }

    public File getFile() {
        return configFile;
    }

    public void backup() {
        plugin.getLogger().warning(LocaleLoader.getString("Console.Config.Outdated", fileName));
        plugin.getLogger().warning(LocaleLoader.getString("Console.Config.BackedUp", fileName));

        try {
            java.nio.file.Files.move(configFile.toPath(), new File(configFile.getPath() + ".old").toPath());
        } catch (IOException e) {
            throw new IllegalStateException("Could not back up " + configFile + ". Original file preserved.", e);
        }

        if (plugin.getResource(fileName) != null) {
            plugin.saveResource(fileName, true);
        }

        plugin.getLogger().warning(LocaleLoader.getString("Console.Config.Reloading", fileName));
        loadFile();
        loadKeys();
    }
}
