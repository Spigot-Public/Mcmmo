package com.gmail.nossr50.util;

import java.io.IOException;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.Tag;

/** The formula and upgrade files contain small scalar maps, never lists or objects. */
public final class InternalYaml {
    private InternalYaml() {}

    public static YamlConfiguration load(Path path, byte[] data) {
        try {
            String text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(data)).toString();
            Node root = new Yaml(new SafeConstructor()).compose(new StringReader(text));
            checkMap(root, "", 0);
            YamlConfiguration yaml = new YamlConfiguration();
            yaml.loadFromString(text);
            return yaml;
        } catch (IOException | InvalidConfigurationException | RuntimeException e) {
            throw new IllegalStateException("Invalid YAML in " + path + ". " + e.getMessage()
                    + " Original file preserved.", e);
        }
    }

    private static void checkMap(Node node, String prefix, int depth) {
        if (!(node instanceof MappingNode) || !Tag.MAP.equals(node.getTag()) || depth > 1) {
            throw new IllegalArgumentException("Expected a mapping at " + (prefix.isEmpty() ? "root" : prefix));
        }
        Set<String> keys = new HashSet<>();
        for (NodeTuple pair : ((MappingNode) node).getValue()) {
            Node key = pair.getKeyNode();
            if (!(key instanceof ScalarNode) || !Tag.STR.equals(key.getTag())) {
                throw new IllegalArgumentException("Expected a text key at " + prefix);
            }
            String name = ((ScalarNode) key).getValue();
            if (!keys.add(name) || name.contains(".") || name.equals("==")) {
                throw new IllegalArgumentException("Duplicate or invalid key " + prefix + name);
            }
            Node value = pair.getValueNode();
            if (value instanceof MappingNode) {
                checkMap(value, prefix + name + ".", depth + 1);
            } else if (!(value instanceof ScalarNode) || !(Tag.BOOL.equals(value.getTag()) || Tag.STR.equals(value.getTag()))) {
                throw new IllegalArgumentException("Invalid value at " + prefix + name);
            }
        }
    }
}
