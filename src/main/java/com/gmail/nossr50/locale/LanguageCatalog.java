package com.gmail.nossr50.locale;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.yaml.snakeyaml.error.YAMLException;

/** Built once at enable. The chat and gameplay threads only read the finished maps. */
final class LanguageCatalog {
    private static final String ROOT = "com.gmail.nossr50.locale.locale";
    private static final ResourceBundle.Control CONTROL =
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);
    private static final Pattern ARG = Pattern.compile("\\{(\\d{1,2})\\}");
    private static final Pattern LEGACY = Pattern.compile("\\[\\[([A-Z_]+)\\]\\]");
    private static final Map<String, Character> CODES = new HashMap<>();

    static {
        for (ChatColor c : ChatColor.values()) CODES.put(c.name(), c.getChar());
        CODES.put("STRIKE", ChatColor.STRIKETHROUGH.getChar());
    }

    final Locale locale;
    private final Map<String, String> bundled;
    private final Map<String, String> messages;

    LanguageCatalog(Locale requested, ConfigurationSection config,
                    Path file, Consumer<String> warn) {
        ResourceBundle source = resource(requested);
        locale = source.getLocale();
        Map<String, String> defaults = defaults(source);
        seed(defaults, config);
        bundled = colored(defaults);
        Map<String, String> merged = new HashMap<>(defaults);
        if (file != null) {
            try {
                String yaml = LanguageFile.loadOrCreate(file, defaults, locale.toString());
                Map<String, String> edits = LanguageFile.parse(yaml, warn);
                // A locale change should translate unedited lines, without overwriting the file.
                String origin = LanguageFile.origin(yaml);
                Map<String, String> old = !origin.isEmpty() && !origin.equals(locale.toString())
                        ? defaults(resource(parseLocale(origin))) : null;
                // A complete language file from a previous release can contain retired
                // sections. Ignore those spare entries without logging each one.
                boolean complete = !origin.isEmpty() && edits.keySet().containsAll(defaults.keySet());
                for (Map.Entry<String, String> entry : edits.entrySet()) {
                    String key = entry.getKey();
                    String text = entry.getValue();
                    if (old != null && text.equals(old.get(key))) continue;
                    String template = defaults.get(key);
                    if (template == null) {
                        if (!complete) warn.accept("Unknown key " + key + ". Check spelling and capitalization.");
                    } else if (!text.equals(template)) {
                        if (valid(key, template, text)) merged.put(key, text);
                        else warn.accept("Invalid text or placeholder at " + key + ". Using the default.");
                    }
                }
            } catch (IOException | YAMLException | IllegalArgumentException | SecurityException e) {
                warn.accept("Unable to load messages. Using defaults without replacing the file. " + e.getMessage());
            } catch (StackOverflowError e) {
                warn.accept("YAML nesting is too deep. Using defaults without replacing the file.");
            }
        }
        messages = colored(merged);
    }

    String text(String key) { return messages.get(key); }
    String original(String key) { return bundled.get(key); }

    static Locale parseLocale(String name) {
        String[] pieces = name.trim().split("[-_ ]");
        if (pieces.length == 0 || !pieces[0].matches("[A-Za-z]{2,3}")) return Locale.US;
        return pieces.length == 1 ? new Locale(pieces[0]) : new Locale(pieces[0], pieces[1]);
    }

    private static ResourceBundle resource(Locale locale) {
        try {
            return ResourceBundle.getBundle(ROOT, locale, CONTROL);
        } catch (MissingResourceException e) {
            return ResourceBundle.getBundle(ROOT, Locale.US, CONTROL);
        }
    }

    static Map<String, String> defaults(ResourceBundle source) {
        ResourceBundle english = resource(Locale.US);
        Map<String, String> map = new LinkedHashMap<>();
        for (String key : english.keySet()) map.put(key, english.getString(key));
        for (String key : source.keySet()) {
            String value = source.getString(key);
            String original = map.get(key);
            if (original == null || original.equals(value) || valid(key, original, value)) map.put(key, value);
        }
        // The original description alone uses commas as separators. Only split on import.
        map.put("mcMMO.Description", String.join("\n", map.get("mcMMO.Description").split(",")));
        for (String name : Arrays.asList("commands", "gameplay", "holiday", "console", "validation", "core")) {
            String file = "locale_extra_" + name + ".properties";
            try (InputStream input = LanguageCatalog.class.getResourceAsStream(file)) {
                if (input == null) throw new IllegalStateException("Missing packaged resource " + file);
                Properties extra = new Properties();
                extra.load(new InputStreamReader(input, StandardCharsets.UTF_8));
                for (String key : extra.stringPropertyNames()) map.putIfAbsent(key, extra.getProperty(key));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read packaged resource " + file, e);
            }
        }
        map.replaceAll((k, v) -> ampersands(v));
        return map;
    }

    private static void seed(Map<String, String> defaults, ConfigurationSection config) {
        if (config != null) {
            for (String key : Arrays.asList("Name", "Messages.Redeemed", "Messages.Invalid", "Messages.Unavailable", "Messages.Own_Head")) {
                copy(defaults, "Head_Rewards." + key, config, "Head_Rewards." + key);
            }
            if (config.isList("Head_Rewards.Lore")) {
                defaults.put("Head_Rewards.Lore", ampersands(String.join("\n", config.getStringList("Head_Rewards.Lore"))));
            }
            copy(defaults, "Chat.PartyPrefix", config, "Commands.partychat.Chat_Prefix_Format");
            copy(defaults, "Chat.AllyPrefix", config, "Commands.partychat.Chat_Prefix_Format_Ally");
            copy(defaults, "Chat.AdminPrefix", config, "Commands.adminchat.Chat_Prefix_Format");
        }
    }

    private static void copy(Map<String, String> values, String key, ConfigurationSection src, String path) {
        if (src.isString(path)) values.put(key, ampersands(src.getString(path)));
    }

    // Existing locale strings use [[GOLD]], etc. Export readable & codes instead.
    static String ampersands(String text) {
        if (!text.contains("[[")) return text;
        Matcher m = LEGACY.matcher(text);
        StringBuffer result = new StringBuffer();
        while (m.find()) {
            Character code = CODES.get(m.group(1));
            if (code != null) m.appendReplacement(result, "&" + code);
        }
        m.appendTail(result);
        return result.toString();
    }

    private static Map<String, String> colored(Map<String, String> input) {
        Map<String, String> result = new HashMap<>();
        input.forEach((k, v) -> result.put(k, ChatColor.translateAlternateColorCodes('&', ampersands(v))));
        return result;
    }

    private static boolean valid(String key, String template, String text) {
        if (text.trim().isEmpty() && (key.endsWith(".SkillName") || key.endsWith(".Name")
                || key.startsWith("Scoreboard.") || key.startsWith("Ability."))) return false;
        if (text.indexOf('{') < 0 && text.indexOf('}') < 0) return true;
        Matcher tokens = ARG.matcher(text);
        int pos = 0;
        while (tokens.find()) {
            if (!template.contains(tokens.group()) || braces(text.substring(pos, tokens.start()))) return false;
            pos = tokens.end();
        }
        return !braces(text.substring(pos));
    }

    private static boolean braces(String text) {
        return text.indexOf('{') >= 0 || text.indexOf('}') >= 0;
    }
}
