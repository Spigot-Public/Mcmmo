package com.gmail.nossr50.credits;

import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.datatypes.skills.SkillType;
import com.gmail.nossr50.locale.MessageStyle;
import com.gmail.nossr50.util.player.UserManager;
import com.gmail.nossr50.util.SafeFiles;
import com.google.common.io.ByteStreams;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;
import java.util.Set;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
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
    private final String prefix;
    private final Map<String, String> messages = new HashMap<>();
    // Redemption prompts outlive the open inventory. Retain only online viewers' snapshots.
    private final Map<UUID, Long> balances = new HashMap<>();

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
        prefix = CreditText.normalize(values.getString("messages.Prefix", ""));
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

    void opened(UUID id, long balance) { balances.put(id, balance); }
    void balanceChanged(UUID id, long balance) { balances.replace(id, balance); }
    void forget(UUID id) { balances.remove(id); }

    String message(String key, String player, long amount) {
        return message(key, new CreditText(null, player, amount, amount, null, -1, -1, 0));
    }

    private String template(String key) {
        return messages.computeIfAbsent(key, name -> {
            String text = values.getString("messages." + name);
            if (text == null && "Unavailable".equals(name)) text = "&cCredits are currently unavailable";
            return text == null ? "" : CreditText.normalize(text);
        });
    }

    String message(String key, CreditText context) {
        String rendered = ChatColor.translateAlternateColorCodes('&', context.render(template(key)));
        if (rendered.trim().isEmpty()) return "";
        switch (key) {
            case "MaxLevel":
            case "Redeem":
            case "Cancelled":
            case "CreditTaken":
            case "CreditsTaken":
            case "CreditsBalance":
            case "OthersBalance":
            case "Locked":
                String label = ChatColor.translateAlternateColorCodes('&', context.render(prefix));
                return new MessageStyle(label).withPrefix(rendered);
            default:
                return rendered;
        }
    }

    void send(CommandSender audience, String key, String player, long amount) {
        String text = format(audience, key, player, amount, null, 0);
        if (!text.isEmpty()) audience.sendMessage(text);
    }

    void skillMessage(Player player, String key, SkillType skill, long amount, long price) {
        String text = format(player, key, player.getName(), amount, skill, price);
        if (!text.isEmpty()) player.sendMessage(text);
    }

    String redemptionPrompt(Player player, SkillType skill) {
        return format(player, "Redeem", player.getName(), 0, skill, 0);
    }

    private String format(CommandSender audience, String key, String player, long amount, SkillType skill, long price) {
        Player viewer = audience instanceof Player ? (Player) audience : null;
        boolean needsProfile = skill != null || template(key).contains("%level_") || prefix.contains("%level_");
        McMMOPlayer profile = viewer != null && needsProfile ? UserManager.getPlayerIfLoaded(viewer) : null;
        // Command replies keep the balance/transaction arguments of the original messages.
        long credits = skill == null ? amount : balances.getOrDefault(viewer.getUniqueId(), 0L);
        int level = skill == null || profile == null ? -1 : profile.getSkillLevel(skill);
        int cap = skill == null ? -1 : skill.getMaxLevel();
        CreditText context = new CreditText(profile, player.isEmpty() ? audience.getName() : player,
                credits, amount, skill, level, cap, price);
        return message(key, context);
    }
}
