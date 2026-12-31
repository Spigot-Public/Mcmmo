package com.gmail.nossr50.locale;

import com.gmail.nossr50.util.SafeFiles;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Consumer;
import org.yaml.snakeyaml.error.YAMLException;

/** Applies only to files with a recognized MCMMO header, after all values have been validated. */
final class LanguageUpgrade {
    private final String origin;
    private final Properties previous = new Properties();

    LanguageUpgrade(String origin) throws IOException {
        this.origin = origin;
        try (InputStream input = LanguageUpgrade.class.getResourceAsStream("lang-upgrade.properties")) {
            if (input == null) throw new IOException("Missing language upgrade rules");
            previous.load(input);
        }
    }

    static String normalizeBrand(String yaml) {
        return yaml.replace("mcMMO", "MCMMO").replace("McMMO", "MCMMO").replace("mcMMo", "MCMMO")
                .replace("的mcmmo统计", "的MCMMO统计");
    }

    // These shared effects still exist. Apply normal validation and locale switching
    // to the translated text under the skill that now owns it.
    String currentKey(String key) {
        switch (key) {
            case "Axes.Ability.Lower": return "Woodcutting.Ability.Lower";
            case "Axes.Ability.Ready": return "Woodcutting.Ability.Ready";
            case "Swords.Combat.Bleeding.Stopped": return "Taming.Combat.Bleeding.Stopped";
            default: return key;
        }
    }

    boolean retired(String key) {
        return "".equals(previous.getProperty(key)) || key.startsWith("Party.") || key.startsWith("Commands.Party.")
                || key.startsWith("Archery.") || key.startsWith("Axes.") || key.startsWith("Swords.") || key.startsWith("Unarmed.")
                || key.startsWith("Guides.Archery.") || key.startsWith("Guides.Axes.")
                || key.startsWith("Guides.Swords.") || key.startsWith("Guides.Unarmed.")
                || key.startsWith("Commands.ptp.") || key.startsWith("Console.") || key.startsWith("Validation.")
                || key.startsWith("UpdateChecker.") || key.equals("Profile.Loading.AdminFailureNotice")
                || key.startsWith("Holiday.Anniversary.") || key.startsWith("Holiday.April.") || key.startsWith("Kraken.");
    }

    boolean oldDefault(String key, String value) {
        if (value.isEmpty()) return false;
        String prior = previous.getProperty(origin + "." + key, previous.getProperty("en_US." + key));
        return value.equals(prior) || value.equals(previous.getProperty("legacy." + key));
    }

    // Existing customizations take priority. The shared lookup message replaces three distinct
    // states, so an explicit missing-player message wins over offline or loading feedback.
    void importCommands(Map<String, String> edits, Map<String, String> merged, int format) {
        if (format >= 4) return;
        String console = edits.get("Commands.NoConsole");
        if (!edits.containsKey("MCMMO.InGameOnly") && console != null
                && !console.equals("This command does not support console usage.")) {
            merged.put("MCMMO.InGameOnly", console);
        }
        if (!edits.containsKey("MCMMO.PlayerNotFound")) {
            for (String key : Arrays.asList("Commands.DoesNotExist", "Commands.Offline", "Commands.NotLoaded")) {
                String text = edits.get(key);
                if (text == null || text.equals("&cPlayer does not exist in the database!")
                        || text.equals("&cThis command does not work for offline players.")
                        || text.equals("&cPlayer profile is not loaded yet.")) continue;
                merged.put("MCMMO.PlayerNotFound", text);
                break;
            }
        }
        if (!edits.containsKey("MCMMO.IncorrectUsage")) {
            String syntax = "/{0}";
            for (int i = 0; i < 4; i++) {
                if (i > 0) syntax += " {" + i + "}";
                String value = edits.get("Commands.Usage." + i);
                if (value == null || value.equals("&cProper usage is " + syntax)) continue;
                if (value.contains(syntax) || value.isEmpty()) {
                    merged.put("MCMMO.IncorrectUsage", value.replace(syntax, "%usage%"));
                    break;
                }
            }
        }
    }

    boolean previousCommandDefault(String key, String value) {
        return ("MCMMO.NoPermission".equals(key) && "&4Insufficient permissions.".equals(value))
                || ("MCMMO.NoSkillNote".equals(key)
                    && ("&8If you don't have access to a skill it will not be shown here.".equals(value)
                        || "&If you don't have access to a skill it will not be shown here".equals(value)));
    }

    boolean previousUsageDefault(String key, String value, String current) {
        if ("MCMMO.IncorrectUsage".equals(key)) return "&cIncorrect Usage: &f%usage%".equals(value);
        return current.equals(CommandMessages.defaultSyntax(key, value));
    }

    void refresh(Path file, String yaml, Map<String, String> edits, Map<String, String> merged,
                 boolean overwrite, Consumer<String> warn) {
        Map<String, String> next = new LinkedHashMap<>(merged);
        // Preserve unrecognized custom entries on disk, without making them active translations.
        edits.forEach((key, value) -> {
            if (!retired(key)) next.putIfAbsent(key, value);
        });
        String normalized = normalizeBrand(yaml);
        if (next.equals(edits) && yaml.equals(normalized)) return;
        try {
            if (Files.isSymbolicLink(file)) throw new IOException("lang.yml is a symbolic link");
            String updated = preserveNotes(normalized, LanguageFile.render(next, origin));
            if (yaml.contains("\r\n")) updated = updated.replace("\n", "\r\n");
            // Never publish partial results, even when a custom key collides with a generated section.
            if (!LanguageFile.parse(updated, problem -> { throw new YAMLException(problem); }).equals(next)) {
                throw new IOException("The updated language file did not round-trip");
            }
            byte[] data = updated.getBytes(StandardCharsets.UTF_8);
            if (data.length > LanguageFile.MAX_BYTES) throw new IOException("Updated file exceeds 4 MiB");
            if (!overwrite) {
                Path preview = file.resolveSibling("lang.yml.new");
                if (Files.isSymbolicLink(preview)) throw new IOException("lang.yml.new is a symbolic link");
                byte[] existing = SafeFiles.readIfExists(preview);
                if (existing == null) SafeFiles.writeIfUnchanged(preview, null, data);
                else if (!Arrays.equals(existing, data)) throw new IOException("Move the existing lang.yml.new aside first");
                return;
            }
            Path recovery = file.toAbsolutePath().getParent().resolve("recovery");
            if (!Files.notExists(recovery, LinkOption.NOFOLLOW_LINKS)
                    && !Files.isDirectory(recovery, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("Expected a local directory at " + recovery);
            }
            byte[] expected = yaml.getBytes(StandardCharsets.UTF_8);
            Path backup = SafeFiles.backup(file);
            if (!Arrays.equals(expected, Files.readAllBytes(backup))) {
                throw new IOException("lang.yml changed while it was being backed up");
            }
            SafeFiles.writeIfUnchanged(file, expected, data);
        } catch (IOException | RuntimeException failure) {
            warn.accept("Automatic update skipped. Using the loaded translations in memory. " + failure.getMessage());
        }
    }

    // Keep administrator notes with their sections when regrouping entries. Ignore old generated
    // instructions and hash signs inside YAML scalar values, e.g. a color or rank in a chat message.
    private static String preserveNotes(String original, String updated) {
        Set<String> boilerplate = new HashSet<>(Arrays.asList(updated.split("\n")));
        Map<String, StringBuilder> notes = new LinkedHashMap<>();
        String section = "";
        for (String line : LanguageFile.commentLines(original)) {
            if (!line.startsWith("#")) {
                section = boilerplate.contains(line) ? line : "";
                continue;
            }
            if (boilerplate.contains(line) || boilerplate.contains("  " + line)
                    || line.startsWith("# MCMMO | lang.yml") || line.startsWith("# MCMMO.Description is retained")
                    || line.equals("# Server notices and warnings. Keep the numbered values for troubleshooting.")
                    || line.startsWith("# Each line under Description is one chat line")
                    || line.startsWith("# (PLAYER) is the player who released")
                    || line.startsWith("# /mcmmo help rows use {0} for the description and")
                    || line.equals("# Restart the server after editing. Missing keys use the original text.")
                    || line.equals("# Head rewards and chat prefixes are imported on first start. Edit them here.")
                    || line.equals("# Head rewards, chat prefixes and Kraken messages are imported on first start. Edit them here.")) continue;
            notes.computeIfAbsent(section, ignored -> new StringBuilder()).append(line).append('\n');
        }
        if (notes.isEmpty()) return updated;
        StringBuilder result = new StringBuilder(updated.length());
        for (String line : updated.split("\n")) {
            result.append(line).append('\n');
            StringBuilder comment = notes.remove(line);
            if (comment != null) result.append(comment);
        }
        return result.toString();
    }
}
