package com.gmail.nossr50.config;

import java.io.StringReader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.Tag;

/** Copy missing blocks from our template without reserializing the user's YAML. */
final class ConfigUpdater {
    private final String[] source;
    private final String[] template;
    private final String newline;
    private final Map<Integer, StringBuilder> additions = new HashMap<Integer, StringBuilder>();

    private ConfigUpdater(String text, String defaults) {
        newline = text.contains("\r\n") ? "\r\n" : "\n";
        source = text.split("(?<=\n)");
        template = defaults.split("\r?\n", -1);
    }

    static String update(String text, String defaults, FileConfiguration expected) throws InvalidConfigurationException {
        return update(text, defaults, expected, new SkillConfigUpgrade());
    }

    static String update(String text, String defaults, FileConfiguration expected, SkillConfigUpgrade upgrade)
            throws InvalidConfigurationException {
        // Terminate the final line so SnakeYAML's end marks always fall on
        // the first line after a block, including at the end of the file.
        if (!text.endsWith("\n")) {
            text += text.contains("\r\n") ? "\r\n" : "\n";
        }
        if (!defaults.endsWith("\n")) {
            defaults += "\n";
        }

        ConfigUpdater updater = new ConfigUpdater(text, defaults);
        Yaml yaml = new Yaml();
        Node root = yaml.compose(new StringReader(text));
        Node bundled = yaml.compose(new StringReader(defaults));
        if (root == null) {
            // An otherwise empty file can still have administrator comments.
            updater.additions.put(updater.source.length, new StringBuilder(defaults.replace("\r\n", "\n").replace("\n", updater.newline)));
        }
        else if (root instanceof MappingNode && bundled instanceof MappingNode) {
            if (upgrade.changed()) {
                updater.cleanGeneratedComments();
                updater.convert((MappingNode) root, "", upgrade, expected, false);
                if (!upgrade.moved.isEmpty()) updater.convert((MappingNode) bundled, "", upgrade, expected, true);
            }
            updater.merge((MappingNode) root, (MappingNode) bundled);
        }
        else {
            throw new InvalidConfigurationException("Expected a YAML mapping");
        }

        String output = updater.render();

        // A misplaced indentation, alias or conflicting path must never change
        // an existing setting, even if the resulting YAML is syntactically valid.
        YamlConfiguration check = new YamlConfiguration();
        check.loadFromString(output);
        if (!check.getKeys(true).equals(expected.getKeys(true))) {
            throw new InvalidConfigurationException("Updated configuration has unexpected keys");
        }
        for (String key : expected.getKeys(true)) {
            if (expected.isConfigurationSection(key) ? !check.isConfigurationSection(key) : !expected.get(key).equals(check.get(key))) {
                throw new InvalidConfigurationException("Updated configuration changed " + key);
            }
        }
        return output;
    }

    private void cleanGeneratedComments() {
        for (int i = 0; i < source.length; i++) {
            if (source[i].trim().equals("# Settings for /<skillname> (e.g. /mining, /unarmed)")) {
                source[i] = source[i].replace("/unarmed", "/taming");
            }
            if (source[i].trim().equals("# Giga Drill Breaker, and Berserk. Resource intensive for larger servers.")) {
                source[i] = source[i].replace("Giga Drill Breaker, and Berserk.", "or Giga Drill Breaker.");
                if (i > 0) source[i - 1] = source[i - 1].replace("Super Breaker,", "Super Breaker");
            }
        }
    }

    // Replace only entries selected by the migration. Line offsets must stay stable
    // until merge() has placed all missing defaults, even for CRLF configuration files.
    private void convert(MappingNode node, String prefix, SkillConfigUpgrade upgrade,
                         FileConfiguration expected, boolean bundled) throws InvalidConfigurationException {
        for (NodeTuple entry : node.getValue()) {
            Node key = entry.getKeyNode();
            Node value = entry.getValueNode();
            if (!(key instanceof ScalarNode)) throw new InvalidConfigurationException("Expected a scalar key");
            String name = ((ScalarNode) key).getValue();
            String path = prefix + name;
            boolean remove = !bundled && upgrade.removed.contains(path);
            if (remove || (bundled ? upgrade.moved : upgrade.parents).contains(path)) {
                if (Boolean.TRUE.equals(node.getFlowStyle())) {
                    throw new InvalidConfigurationException("Cannot edit an inline YAML mapping at " + path);
                }
                int start = key.getStartMark().getLine();
                if (bundled) {
                    // The migrated numeric/boolean value may be part of a whole missing section.
                    template[start] = template[start].substring(0, key.getStartMark().getColumn()) +
                            name + ": " + expected.get(path);
                    continue;
                }
                int end = value.getEndMark().getLine();
                if (end == start || (value instanceof ScalarNode && value.getEndMark().getColumn() > 0)) end++;
                if (end > start + 1) end = beforeComments(source, end);
                if (remove) {
                    // Only discard the headings belonging to the bundled legacy settings.
                    if (path.equals("Skills.Archery") && start >= 2 && source[start - 2].trim().startsWith("# For Archery,")
                            && source[start - 1].trim().startsWith("# These settings apply even when")) start -= 2;
                    if (start >= 3 && source[start - 2].trim().equals("#  Settings for " + name)
                            && source[start - 1].trim().equals("###") && source[start - 3].trim().equals("#")) start -= 3;
                }
                for (int line = start; line < end; line++) source[line] = "";
                if (!remove) {
                    String list = new Yaml().dumpAs(expected.get(path), Tag.SEQ, DumperOptions.FlowStyle.FLOW).trim();
                    source[start] = name + ": " + list + newline;
                }
            }
            else if (value instanceof MappingNode && upgrade.hasDescendants(path + ".", bundled)) {
                convert((MappingNode) value, path + ".", upgrade, expected, bundled);
            }
        }
    }

    private void merge(MappingNode current, MappingNode defaults) throws InvalidConfigurationException {
        Map<String, Node> existing = new HashMap<String, Node>();
        for (NodeTuple entry : current.getValue()) {
            Node key = entry.getKeyNode();
            if (!(key instanceof ScalarNode) || existing.put(((ScalarNode) key).getValue(), entry.getValueNode()) != null) {
                throw new InvalidConfigurationException("Complex or duplicate YAML key at line " + (key.getStartMark().getLine() + 1));
            }
        }

        StringBuilder missing = new StringBuilder();
        int indent = current.getStartMark().getColumn();
        List<NodeTuple> entries = defaults.getValue();
        for (int i = 0; i < entries.size(); i++) {
            NodeTuple entry = entries.get(i);
            ScalarNode key = (ScalarNode) entry.getKeyNode();
            Node value = existing.get(key.getValue());
            int next = i + 1 < entries.size() ? entries.get(i + 1).getKeyNode().getStartMark().getLine() : defaults.getEndMark().getLine();
            int end = beforeComments(template, next);
            if (value != null) {
                if (value instanceof MappingNode && entry.getValueNode() instanceof MappingNode) {
                    merge((MappingNode) value, (MappingNode) entry.getValueNode());
                }
                else if (Tag.NULL.equals(value.getTag()) && ((ScalarNode) value).getValue().isEmpty() && entry.getValueNode() instanceof MappingNode) {
                    // A heading with all its children removed parses as a null scalar.
                    int line = value.getStartMark().getLine() + 1;
                    append(additionsAt(line), key.getStartMark().getLine() + 1, end, key.getStartMark().getColumn(), indent);
                }
                continue;
            }

            if (Boolean.TRUE.equals(current.getFlowStyle())) {
                throw new InvalidConfigurationException("Cannot insert a block into an inline YAML mapping");
            }

            // Take a whole entry, including its own leading comments. Matching
            // inside this parent keeps repeated leaf names independent.
            int start = key.getStartMark().getLine();
            while (start > 0 && template[start - 1].trim().startsWith("#")) {
                start--;
            }
            append(missing, start, end, key.getStartMark().getColumn(), indent);
        }

        // Nested sections can end on the same line as their parent. Record
        // the innermost additions first so they stay in the proper section.
        if (missing.length() > 0) {
            additionsAt(beforeComments(source, current.getEndMark().getLine())).append(missing);
        }
    }

    private StringBuilder additionsAt(int line) {
        if (!additions.containsKey(line)) {
            additions.put(line, new StringBuilder());
        }
        return additions.get(line);
    }

    private void append(StringBuilder output, int start, int end, int originalIndent, int indent) {
        for (int line = start; line < end; line++) {
            if (!template[line].trim().isEmpty()) {
                for (int space = 0; space < indent; space++) {
                    output.append(' ');
                }
                output.append(template[line].substring(originalIndent));
            }
            output.append(newline);
        }
    }

    private static int beforeComments(String[] lines, int line) {
        while (line > 0 && (lines[line - 1].trim().startsWith("#") || lines[line - 1].trim().isEmpty())) {
            line--;
        }
        return line;
    }

    private String render() {
        StringBuilder output = new StringBuilder();
        for (int line = 0; line <= source.length; line++) {
            if (additions.containsKey(line)) {
                output.append(additions.get(line));
            }
            if (line < source.length) {
                output.append(source[line]);
            }
        }
        return output.toString();
    }
}
