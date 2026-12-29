package com.gmail.nossr50.config;

import com.gmail.nossr50.locale.Diagnostic;
import com.gmail.nossr50.util.SafeFiles;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.logging.Level;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.error.YAMLException;

import com.google.common.io.ByteStreams;

public abstract class AutoUpdateConfigLoader extends ConfigLoader {
    public AutoUpdateConfigLoader(String relativePath, String fileName) {
        super(relativePath, fileName);
    }

    public AutoUpdateConfigLoader(String fileName) {
        super(fileName);
    }

    @Override
    protected void loadFile() {
        super.loadFile();

        try {
            String template = readTemplate();
            YamlConfiguration defaults = new YamlConfiguration();
            defaults.loadFromString(template);

            SkillConfigUpgrade upgrade = new SkillConfigUpgrade();
            upgrade.apply(fileName, config, defaults);
            if (!upgrade.changed() && config.getKeys(true).containsAll(defaults.getKeys(true))) {
                return;
            }

            // Apply missing settings in memory even when writing .new or when
            // the server cannot safely replace the file.
            for (String key : defaults.getKeys(true)) {
                if (config.contains(key)) {
                    if (defaults.isConfigurationSection(key) && !config.isConfigurationSection(key)) {
                        throw new InvalidConfigurationException("Expected a section at " + key);
                    }
                    continue;
                }

                if (defaults.isConfigurationSection(key)) {
                    config.createSection(key);
                }
                else {
                    config.set(key, defaults.get(key));
                }
            }

            Path source = getFile().toPath();
            byte[] original = Files.readAllBytes(source);
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(original)).toString();
            String output = ConfigUpdater.update(text, template, config, upgrade);

            // Config may still be loading, so use the plugin's configuration directly.
            boolean overwrite = plugin.getConfig().getBoolean("General.Config_Update_Overwrite", true);
            byte[] data = output.getBytes(StandardCharsets.UTF_8);
            if (overwrite) {
                if (upgrade.changed()) {
                    Path backup = SafeFiles.backup(source);
                    if (!Arrays.equals(original, Files.readAllBytes(backup))) {
                        throw new IOException(fileName + " changed while it was being backed up");
                    }
                }
                SafeFiles.writeIfUnchanged(source, original, data);
            }
            else {
                Path preview = source.resolveSibling(fileName + ".new");
                if (Files.isSymbolicLink(preview)) throw new IOException("Cannot write to symbolic link " + preview);
                byte[] existing = SafeFiles.readIfExists(preview);
                if (existing == null) SafeFiles.writeIfUnchanged(preview, null, data);
                else if (!Arrays.equals(existing, data)) throw new IOException("Move the existing " + preview + " aside first");
            }
        }
        catch (IOException | InvalidConfigurationException | YAMLException e) {
            plugin.getLogger().log(Level.WARNING, Diagnostic.CONFIG_UPDATE_FAILED.format(getFile()), e);
        }
    }

    private String readTemplate() throws IOException {
        try (InputStream input = plugin.getResource(fileName)) {
            if (input == null) {
                throw new IOException("Missing bundled resource " + fileName);
            }

            return new String(ByteStreams.toByteArray(input), StandardCharsets.UTF_8);
        }
    }
}
