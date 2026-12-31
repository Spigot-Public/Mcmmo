package com.gmail.nossr50.credits;

import com.gmail.nossr50.locale.MessageStyle;
import com.gmail.nossr50.util.SafeFiles;
import com.google.common.io.ByteStreams;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;

/** Credits.yml contains the menu and player messages. Balances never go in editable YAML. */
final class CreditSettings {
    static final String FILE = "Credits.yml";
    private final YamlConfiguration values;
    private final MessageStyle style;

    static CreditSettings load(JavaPlugin plugin) throws IOException, InvalidConfigurationException {
        Path file = plugin.getDataFolder().toPath().resolve(FILE);
        byte[] bundled;
        try (InputStream input = plugin.getResource(FILE)) {
            if (input == null) throw new IOException("Missing bundled " + FILE);
            bundled = ByteStreams.toByteArray(input);
        }
        if (Files.notExists(file, LinkOption.NOFOLLOW_LINKS)) SafeFiles.writeIfUnchanged(file, null, bundled);
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        return new CreditSettings(text, new String(bundled, StandardCharsets.UTF_8));
    }

    CreditSettings(String text, String defaults) throws InvalidConfigurationException {
        YamlConfiguration base = new YamlConfiguration();
        base.loadFromString(defaults);
        values = new YamlConfiguration();
        values.loadFromString(text);
        checkKeys(new Yaml().compose(new StringReader(text)), "", 0);
        if (!values.isConfigurationSection("messages")) {
            throw new InvalidConfigurationException("Expected a messages section in " + FILE);
        }
        for (String key : base.getConfigurationSection("messages").getKeys(false)) {
            String path = "messages." + key;
            if (values.contains(path) && !values.isString(path)) {
                throw new InvalidConfigurationException("Expected a text message at " + path);
            }
        }
        // Read only the local prefix. Existing files without it keep their original messages.
        style = new MessageStyle(ChatColor.translateAlternateColorCodes('&', values.getString("messages.Prefix", "")));
        // Never inherit a sale from the bundled file. An omitted skill stays off sale.
        base.set("Prices", null);
        values.setDefaults(base);
    }

    // The version of SnakeYAML on 1.8.8 silently keeps only the last duplicate.
    private static void checkKeys(Node node, String path, int depth) throws InvalidConfigurationException {
        if (!(node instanceof MappingNode)) return;
        if (depth > 12) throw new InvalidConfigurationException("Excessive nesting in " + FILE);
        Set<String> keys = new HashSet<>();
        for (NodeTuple item : ((MappingNode) node).getValue()) {
            Node key = item.getKeyNode();
            if (!(key instanceof ScalarNode)) throw new InvalidConfigurationException("Expected a key at " + path);
            String name = ((ScalarNode) key).getValue();
            if (!keys.add(name)) throw new InvalidConfigurationException("Duplicate " + path + name
                    + " on line " + (key.getStartMark().getLine() + 1));
            checkKeys(item.getValueNode(), path + name + ".", depth + 1);
        }
    }

    YamlConfiguration values() { return values; }

    String message(String key, String player, long amount) {
        String text = values.getString("messages." + key);
        if (text == null && "Unavailable".equals(key)) text = "&cCredits are currently unavailable";
        if (text == null || text.trim().isEmpty()) return "";
        String number = Long.toString(amount);
        String rendered = ChatColor.translateAlternateColorCodes('&', text
                .replace("%player%", player).replace("%Player%", player)
                .replace("%amount%", number).replace("%Amount%", number)
                .replace("%credits%", number).replace("%Credits%", number));
        switch (key) {
            case "MaxLevel":
            case "Redeem":
            case "CreditTaken":
            case "CreditsTaken":
            case "CreditsBalance":
            case "OthersBalance":
            case "Locked":
                return style.withPrefix(rendered);
            default:
                return rendered;
        }
    }

    void send(CommandSender audience, String key, String player, long amount) {
        String text = message(key, player, amount);
        if (!text.isEmpty()) audience.sendMessage(text);
    }
}
