package com.gmail.nossr50.locale;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

import org.bukkit.ChatColor;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class LocaleLoader {
    private static volatile LanguageCatalog catalog;
    private static Logger log = Logger.getLogger("MCMMO");
    private static final Set<String> warned = ConcurrentHashMap.newKeySet();

    private LocaleLoader() {}

    // Run before command registration and any cached labels or enum initializers.
    public static void initialize(JavaPlugin plugin) {
        log = plugin.getLogger();
        Path folder = plugin.getDataFolder().toPath();
        Path file = folder.resolve("lang.yml");
        try {
            // JavaPlugin.getConfig() can silently return defaults when a legacy file
            // is malformed. Never freeze those defaults into a new language file.
            if (Files.notExists(file) && Files.isRegularFile(folder.resolve("config.yml"))) {
                new YamlConfiguration().load(folder.resolve("config.yml").toFile());
            }
        } catch (IOException | InvalidConfigurationException e) {
            if (Files.notExists(file)) file = null;
            log.warning("Could not import all existing messages. Check config.yml. " + e.getMessage());
        }
        Locale requested = LanguageCatalog.parseLocale(plugin.getConfig().getString("General.Locale", "en_US"));
        catalog = new LanguageCatalog(requested, plugin.getConfig(), file,
                warning -> log.warning("lang.yml: " + warning));
    }

    private static LanguageCatalog current() {
        LanguageCatalog value = catalog;
        if (value == null) {
            synchronized (LocaleLoader.class) {
                if (catalog == null) {
                    catalog = new LanguageCatalog(Locale.US, null, null, log::warning);
                }
                value = catalog;
            }
        }
        return value;
    }

    // Plugins using our language API may still pass the old namespace.
    private static String keyName(String key) {
        return key.startsWith("mcMMO.") ? "MCMMO" + key.substring(5) : key;
    }

    public static boolean hasKey(String key) { return current().text(keyName(key)) != null; }

    /** Configured translation without MCMMO's general chat prefix. */
    public static String getUnprefixedString(String key) {
        return lookup(key, false);
    }

    public static String getString(String key) {
        return lookup(key, true);
    }

    private static String lookup(String key, boolean styled) {
        LanguageCatalog source = current();
        String name = keyName(key);
        String result = styled ? source.display(name) : source.text(name);
        if (result != null) return result;
        if (!key.startsWith("Guides.") && warned.add(key)) log.warning("Could not find locale string: " + key);
        return '!' + key + '!';
    }

    public static String getBundledString(String key) {
        String original = current().original(keyName(key));
        return original == null ? '!' + key + '!' : original;
    }

    public static String adminProfileFailure(String playerName) {
        return MessageStyle.adminProfileFailure(getString("MCMMO.Prefix"), getCurrentLocale().getLanguage(), playerName);
    }

    public static String[] getLines(String key) {
        String text = getString(key);
        return text.isEmpty() ? new String[0] : text.split("\n", -1);
    }

    public static String getString(String key, Object... messageArguments) {
        String text = getString(key);
        try {
            return render(text, messageArguments);
        } catch (IllegalArgumentException e) {
            if (warned.add(key)) log.warning("lang.yml: Invalid message format at " + key + ". Using the default.");
            String original = getBundledString(key);
            try {
                return render(original, messageArguments);
            } catch (IllegalArgumentException ignored) {
                return original;
            }
        }
    }

    static String render(String text, Object[] args) {
        if (args == null || args.length == 0 || text.indexOf('{') == -1) return text;
        return new MessageFormat(text.replace("'", "''"), Locale.US).format(args);
    }

    // Color the template only. Display names and other argument values are data.
    public static String formatString(String text, Object... messageArguments) {
        String colored = ChatColor.translateAlternateColorCodes('&', LanguageCatalog.ampersands(text));
        try {
            return render(colored, messageArguments);
        } catch (IllegalArgumentException e) {
            return colored;
        }
    }

    public static Locale getCurrentLocale() { return current().locale; }
}
