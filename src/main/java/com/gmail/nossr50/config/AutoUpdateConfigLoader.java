package com.gmail.nossr50.config;

import com.gmail.nossr50.locale.LocaleLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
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

            if (config.getKeys(true).containsAll(defaults.getKeys(true))) {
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
            String output = ConfigUpdater.update(text, template, config);

            // Config may still be loading, so use the plugin's configuration directly.
            boolean overwrite = plugin.getConfig().getBoolean("General.Config_Update_Overwrite", true);
            Path target = overwrite ? source.toRealPath() : source.resolveSibling(fileName + ".new");
            Path temp = Files.createTempFile(target.getParent(), fileName, ".tmp");
            try {
                Files.write(temp, output.getBytes(StandardCharsets.UTF_8));
                if (!Arrays.equals(original, Files.readAllBytes(source))) {
                    throw new IOException("File changed during update");
                }
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            }
            finally {
                Files.deleteIfExists(temp);
            }
        }
        catch (IOException | InvalidConfigurationException | YAMLException e) {
            plugin.getLogger().log(Level.WARNING, LocaleLoader.getString("Console.Config.UpdateFailed", getFile()), e);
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
