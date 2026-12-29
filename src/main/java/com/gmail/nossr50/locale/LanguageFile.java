package com.gmail.nossr50.locale;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.events.Event;
import org.yaml.snakeyaml.events.ScalarEvent;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

/** Lossless, grouped YAML for language keys. Some original keys are both a leaf
 * and a prefix (e.g. Commands.Stats and Commands.Stats.Self), so a Bukkit
 * ConfigurationSection with its default dot separator cannot represent them. */
final class LanguageFile {
    private static final List<String> COMMON = Arrays.asList("MCMMO.Prefix", "MCMMO.NoPermission", "MCMMO.InGameOnly",
            "MCMMO.PlayerNotFound", "MCMMO.IncorrectUsage", "MCMMO.NoSkillNote");
    private static final List<String> FIRST = Arrays.asList("MCMMO", "MOTD", "Head_Rewards", "Chat",
            "Commands", "Inspect", "Teleport", "Stats", "Scoreboard", "Profile");
    private static final List<String> LAST = Arrays.asList("Guides", "Console", "Validation");
    static final int MAX_BYTES = 4 * 1024 * 1024;
    private static final String HEADER = "# MCMMO | lang.yml";
    private static final String ORIGIN = "# Generated from locale ";

    private LanguageFile() {}

    private static int priority(String section) {
        if (FIRST.contains(section)) return FIRST.indexOf(section);
        if (LAST.contains(section)) return FIRST.size() + 1 + LAST.indexOf(section);
        return FIRST.size();
    }

    private static String group(String key) {
        int dot = key.indexOf('.');
        return dot < 0 ? "" : key.substring(0, dot);
    }

    static String render(Map<String, String> defaults, String locale) {
        StringBuilder out = new StringBuilder(96000);
        out.append(HEADER).append(" | format 5\n").append(ORIGIN).append(locale).append('\n')
            .append("# Edit the text on the right. Keep the keys and their capitalization.\n")
            .append("# Use & color codes. Keep {0}, {1}, etc. where you want the values to appear.\n")
            .append("# The version line is under MOTD.Version. Permission denials use MCMMO.NoPermission.\n")
            .append("# Head rewards and the admin chat prefix are imported on first start. Edit them here.\n")
            .append("# Restart after editing. Keep the first two lines for automatic upgrades and backups.\n");
        String current = null;
        String currentSubgroup = null;
        Comparator<String> order = Comparator.comparingInt((String key) -> priority(group(key)))
                .thenComparing(LanguageFile::group).thenComparingInt(key -> COMMON.contains(key) ? COMMON.indexOf(key) : COMMON.size())
                .thenComparing(Comparator.naturalOrder());
        for (String key : defaults.keySet().stream().sorted(order).toArray(String[]::new)) {
            String section = group(key);
            if (!section.equals(current)) {
                current = section;
                currentSubgroup = null;
                out.append('\n');
                if (section.equals("Head_Rewards")) {
                    out.append("# %victim% is the head owner. %credits% is the reward. A blank message is silent.\n");
                } else if (section.equals("Chat")) {
                    out.append("# {0} is the sender's display name.\n");
                } else if (section.equals("Scoreboard")) {
                    out.append("# Keep scoreboard labels short for Minecraft 1.8.8.\n");
                } else if (section.equals("Console")) {
                    out.append("# Server notices and warnings. Keep the numbered values for troubleshooting.\n");
                }
                if (!section.isEmpty()) out.append(keyText(section)).append(":\n");
            }
            String field = key.substring(section.isEmpty() ? 0 : section.length() + 1);
            String indent = section.isEmpty() ? "" : "  ";
            String subgroup = group(field);
            if (!subgroup.isEmpty() && !defaults.containsKey(section + "." + subgroup)) {
                if (!subgroup.equals(currentSubgroup)) {
                    if (key.startsWith("Commands.Help.")) {
                        out.append("  # /mcmmo help rows use {0} for the description.\n");
                    }
                    out.append(indent).append(keyText(subgroup)).append(":\n");
                    currentSubgroup = subgroup;
                }
                indent += "  ";
                field = field.substring(subgroup.length() + 1);
            }
            out.append(indent).append(keyText(field)).append(':');
            String value = defaults.get(key);
            if (key.equals("Head_Rewards.Lore") && value.isEmpty()) {
                out.append(" []\n");
            } else if (value.indexOf('\n') >= 0 || key.equals("Head_Rewards.Lore")) {
                for (String line : value.split("\n", -1)) {
                    out.append('\n').append(indent).append("  - ").append(quote(line));
                }
                out.append('\n');
            } else {
                out.append(' ').append(quote(value)).append('\n');
            }
        }
        return out.toString();
    }

    private static String keyText(String text) {
        return text.matches("[A-Za-z_][A-Za-z0-9_.-]*") && !text.matches("(?i)yes|no|true|false|on|off|null")
                ? text : quote(text);
    }

    private static String quote(String s) {
        StringBuilder out = new StringBuilder(s.length() + 4).append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') out.append('\\').append(c);
            else if (c < 32 || (c >= 127 && c <= 159) || c == 0x2028 || c == 0x2029 || c == 0xfeff)
                out.append(String.format("\\u%04x", (int)c));
            else out.append(c);
        }
        return out.append('"').toString();
    }

    static int generatedFormat(String yaml) {
        String first = yaml.split("\n", 2)[0].trim();
        if (first.equals(HEADER)) return 1;
        if (first.equals(HEADER + " | format 2")) return 2;
        if (first.equals(HEADER + " | format 3")) return 3;
        if (first.equals(HEADER + " | format 4")) return 4;
        if (first.equals(HEADER + " | format 5")) return 5;
        return 0;
    }

    static String origin(String yaml) {
        for (String line : yaml.split("\n", 4)) {
            if (line.startsWith(ORIGIN)) return line.substring(ORIGIN.length()).trim();
        }
        return "";
    }

    static List<String> commentLines(String yaml) {
        String[] lines = yaml.split("\\r?\\n", -1);
        int[] ends = new int[lines.length];
        // Only text following the last scalar on a line can be a YAML comment.
        for (Event event : new Yaml(new SafeConstructor()).parse(new StringReader(yaml))) {
            if (!(event instanceof ScalarEvent)) continue;
            int last = event.getEndMark().getLine();
            for (int i = event.getStartMark().getLine(); i < last; i++) ends[i] = lines[i].length();
            ends[last] = event.getEndMark().getColumn();
        }
        List<String> result = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            int hash = line.indexOf('#', ends[i]);
            String left = hash < 0 ? line : line.substring(0, hash).trim();
            if (!line.startsWith(" ") && left.endsWith(":")) result.add(left);
            if (hash >= 0) result.add(line.substring(hash).trim());
        }
        return result;
    }

    static String loadOrCreate(Path file, Map<String, String> defaults, String locale) throws IOException {
        if (Files.notExists(file)) {
            Files.createDirectories(file.getParent());
            Path tmp = Files.createTempFile(file.getParent(), "lang-", ".tmp");
            try {
                Files.write(tmp, render(defaults, locale).getBytes(StandardCharsets.UTF_8));
                Files.move(tmp, file); // never replace an administrator's file
            } finally {
                Files.deleteIfExists(tmp);
            }
        }
        if (Files.size(file) > MAX_BYTES) throw new IOException("lang.yml is larger than 4 MiB");
        return StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(Files.readAllBytes(file))).toString();
    }

    // Read YAML nodes without constructing arbitrary Java objects. This also lets
    // us detect duplicate keys on 1.8 servers with older SnakeYAML releases.
    static Map<String, String> parse(String yaml, Consumer<String> warn) {
        Node doc = new Yaml(new SafeConstructor()).compose(new StringReader(yaml));
        if (!(doc instanceof MappingNode)) throw new YAMLException("Expected a mapping of language sections");
        Map<String, String> entries = new LinkedHashMap<>();
        flatten((MappingNode) doc, "", 0, entries, new HashSet<Node>(), warn);
        if (entries.isEmpty()) throw new YAMLException("No language entries found");
        return entries;
    }

    private static void flatten(MappingNode node, String prefix, int depth, Map<String, String> entries,
                                Set<Node> visited, Consumer<String> warn) {
        if (depth > 12 || !visited.add(node) || !Tag.MAP.equals(node.getTag()))
            throw new YAMLException("Unexpected or repeated section at " + prefix);
        Set<String> names = new HashSet<>();
        for (NodeTuple tuple : node.getValue()) {
            Node name = tuple.getKeyNode();
            if (!(name instanceof ScalarNode)) throw new YAMLException("Invalid key under " + prefix);
            String child = ((ScalarNode) name).getValue();
            String key = prefix + child;
            String where = key + " (line " + (name.getStartMark().getLine() + 1) + ")";
            if (!names.add(child) || entries.containsKey(key)) throw new YAMLException("Duplicate key " + where);
            Node value = tuple.getValueNode();
            if (value instanceof MappingNode) {
                flatten((MappingNode) value, key + ".", depth + 1, entries, visited, warn);
            } else if (isText(value)) {
                entries.put(key, ((ScalarNode) value).getValue());
            } else if (value instanceof SequenceNode && Tag.SEQ.equals(value.getTag())) {
                StringBuilder lines = new StringBuilder();
                boolean valid = true;
                int count = 0;
                for (Node line : ((SequenceNode) value).getValue()) {
                    if (!isText(line) || !visited.add(line)) {
                        valid = false;
                        break;
                    }
                    if (count++ > 0) lines.append('\n');
                    lines.append(((ScalarNode) line).getValue());
                }
                if (valid) entries.put(key, lines.toString());
                else warn.accept("Expected a list of text lines at " + where + ". Using the default.");
            } else {
                warn.accept("Expected quoted text at " + where + ". Using the default.");
            }
        }
    }

    private static boolean isText(Node node) {
        return node instanceof ScalarNode && Tag.STR.equals(node.getTag());
    }
}
