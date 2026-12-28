package com.gmail.nossr50.util.upgrade;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;
import com.gmail.nossr50.util.InternalYaml;
import com.gmail.nossr50.util.SafeFiles;
import java.util.EnumSet;
import java.util.Set;

import com.gmail.nossr50.config.ConfigLoader;
import com.gmail.nossr50.datatypes.database.UpgradeType;

public class UpgradeManager extends ConfigLoader {
    private byte[] original;
    private final Set<UpgradeType> setNeededUpgrades;

    public UpgradeManager() {
        super("upgrades.yml");

        setNeededUpgrades = EnumSet.allOf(UpgradeType.class);

        loadKeys();
    }

    /**
     * Check if the given {@link UpgradeType} is necessary.
     *
     * @param type Upgrade type to check
     *
     * @return true if plugin data needs to have the given upgrade
     */
    public synchronized boolean shouldUpgrade(final UpgradeType type) {
        return setNeededUpgrades.contains(type);
    }

    /**
     * Set the given {@link UpgradeType} as completed. Does nothing if
     * the upgrade was applied previously.
     *
     * @param type Upgrade type to set as complete
     */
    public synchronized void setUpgradeCompleted(final UpgradeType type) {
        if (!setNeededUpgrades.contains(type)) return;
        String key = "Upgrades_Finished." + type;
        Object previous = config.get(key);
        config.set(key, true);
        config.options().header("WARNING: DO NOT MODIFY THIS CONFIG").copyHeader(false);
        byte[] updated = config.saveToString().getBytes(StandardCharsets.UTF_8);
        try {
            SafeFiles.writeIfUnchanged(getFile().toPath(), original, updated);
            original = updated;
            setNeededUpgrades.remove(type);
        } catch (IOException e) {
            config.set(key, previous);
            throw new IllegalStateException("Cannot record " + type + " in " + getFile() + ". " + e.getMessage(), e);
        }
    }

    @Override
    protected void readConfig() {
        try {
            original = Files.readAllBytes(getFile().toPath());
            config = InternalYaml.load(getFile().toPath(), original);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + getFile(), e);
        }
    }

    @Override
    protected void loadKeys() {
        requireSection("Upgrades_Finished");
        for (String key : config.getConfigurationSection("Upgrades_Finished").getKeys(false)) {
            if (!config.isBoolean("Upgrades_Finished." + key)) {
                throw new IllegalStateException("Invalid " + getFile() + " at Upgrades_Finished." + key
                        + ". Expected true or false.");
            }
        }
        for (UpgradeType type : UpgradeType.values()) {
            if (config.getBoolean("Upgrades_Finished." + type.toString())) {
                setNeededUpgrades.remove(type);
            }
        }

        plugin.debug("Needed upgrades: " + Arrays.toString(setNeededUpgrades.toArray(new UpgradeType[setNeededUpgrades.size()])));
    }
}
