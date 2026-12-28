package com.gmail.nossr50.config.skills.alchemy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import com.gmail.nossr50.config.ConfigLoader;
import com.gmail.nossr50.datatypes.skills.alchemy.AlchemyPotion;
import com.gmail.nossr50.locale.LocaleLoader;

public class PotionConfig extends ConfigLoader {
    private static final String[] TIERS = { "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight" };
    private static PotionConfig instance;

    private final List<List<ItemStack>> ingredients = new ArrayList<List<ItemStack>>();
    private final Map<Short, AlchemyPotion> potionMap = new HashMap<Short, AlchemyPotion>();

    private PotionConfig() {
        super("potions.yml");
        loadKeys();
    }

    public static PotionConfig getInstance() {
        if (instance == null) {
            instance = new PotionConfig();
        }

        return instance;
    }

    public List<ItemStack> getIngredients(int tier) {
        return ingredients.get(tier < 1 || tier > TIERS.length ? 0 : tier - 1);
    }

    public boolean isValidPotion(ItemStack item) {
        return item != null && item.getType() == Material.POTION && potionMap.containsKey(item.getDurability());
    }

    public AlchemyPotion getPotion(short durability) {
        return potionMap.get(durability);
    }

    @Override
    protected void loadKeys() {
        loadConcoctions();
        loadPotionMap();
    }

    private void loadConcoctions() {
        ingredients.clear();
        for (String tier : TIERS) {
            String path = "Concoctions.Tier_" + tier + "_Ingredients";
            List<ItemStack> items = new ArrayList<ItemStack>();
            if (!config.isList(path)) {
                warn(path, LocaleLoader.getString("Console.Alchemy.IngredientList"));
            }

            for (Object ingredient : config.getList(path, Collections.emptyList())) {
                if (!(ingredient instanceof String)) {
                    warn(path, LocaleLoader.getString("Console.Alchemy.NonTextIngredient", String.valueOf(ingredient)));
                    continue;
                }

                try {
                    items.add(loadIngredient((String) ingredient));
                }
                catch (IllegalArgumentException e) {
                    warn(path, LocaleLoader.getString("Console.Alchemy.InvalidIngredient", ingredient, e.getMessage()));
                }
            }

            if (!ingredients.isEmpty()) {
                items.addAll(ingredients.get(ingredients.size() - 1));
            }
            ingredients.add(items);
        }
    }

    private void loadPotionMap() {
        potionMap.clear();
        ConfigurationSection potions = config.getConfigurationSection("Potions");
        if (potions == null) {
            warn("Potions", LocaleLoader.getString("Console.Alchemy.Definitions"));
            return;
        }

        // Parse items first so recipes can reference later entries and each other.
        Map<String, Short> identifiers = new HashMap<String, Short>();
        for (String key : potions.getKeys(false)) {
            try {
                AlchemyPotion potion = loadPotion(potions.getConfigurationSection(key));
                short value = potion.getDataValue();
                if (potionMap.containsKey(value)) {
                    throw new IllegalArgumentException("Duplicate 1.8 potion data value " + value);
                }

                potionMap.put(value, potion);
                identifiers.put(key, value);
            }
            catch (IllegalArgumentException e) {
                warn("Potions." + key, LocaleLoader.getString("Console.Alchemy.InvalidPotion", e.getMessage()));
            }
        }

        for (Map.Entry<String, Short> entry : identifiers.entrySet()) {
            ConfigurationSection section = potions.getConfigurationSection(entry.getKey());
            if (section.isConfigurationSection("Children")) {
                loadChildren(section.getConfigurationSection("Children"), potionMap.get(entry.getValue()), identifiers);
            }
        }

        plugin.debug("Loaded " + potionMap.size() + " Alchemy potions, skipped " + (potions.getKeys(false).size() - potionMap.size()) + ".");
    }

    private AlchemyPotion loadPotion(ConfigurationSection section) {
        if (section == null) {
            throw new IllegalArgumentException("Expected a potion section");
        }
        if (section.contains("Children") && !section.isConfigurationSection("Children")) {
            throw new IllegalArgumentException("Children must map ingredients to potions");
        }
        if (section.isConfigurationSection("Name") || section.isList("Name")) {
            throw new IllegalArgumentException("Name must be text");
        }

        String name = section.getString("Name");
        if (name != null) {
            name = ChatColor.translateAlternateColorCodes('&', name);
        }

        List<String> lore = new ArrayList<String>();
        for (String line : strings(section, "Lore")) {
            lore.add(ChatColor.translateAlternateColorCodes('&', line));
        }

        List<PotionEffect> effects = new ArrayList<PotionEffect>();
        for (String effect : strings(section, "Effects")) {
            String[] parts = effect.trim().split("\\s+");
            PotionEffectType type = PotionEffectType.getByName(parts[0]);
            int amplifier = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            int duration = parts.length > 2 ? Integer.parseInt(parts[2]) : 0;
            if (type == null || parts.length > 3 || amplifier < 0 || amplifier > 255 || duration < 0) {
                throw new IllegalArgumentException("Invalid effect " + effect);
            }

            effects.add(new PotionEffect(type, duration, amplifier));
        }

        short value = LegacyPotionData.read(section, effects);
        return new AlchemyPotion(value, name, lore, effects, new HashMap<ItemStack, Short>());
    }

    private List<String> strings(ConfigurationSection section, String key) {
        List<String> strings = section.getStringList(key);
        if (section.contains(key) && (!section.isList(key) || section.getList(key).size() != strings.size())) {
            throw new IllegalArgumentException(key + " must be a list of strings");
        }
        return strings;
    }

    private void loadChildren(ConfigurationSection children, AlchemyPotion potion, Map<String, Short> identifiers) {
        for (String key : children.getKeys(false)) {
            try {
                ItemStack ingredient = loadIngredient(key);
                String target = children.getString(key);
                Short value = identifiers.get(target);
                if (value == null && target != null && target.matches("[0-9]+")) {
                    value = Short.valueOf(target);
                }
                if (value == null || !potionMap.containsKey(value)) {
                    throw new IllegalArgumentException("Unknown potion " + target);
                }
                if (potion.getChildren().containsKey(ingredient)) {
                    throw new IllegalArgumentException("Duplicate ingredient " + key);
                }

                potion.getChildren().put(ingredient, value);
            }
            catch (IllegalArgumentException e) {
                warn(children.getCurrentPath() + "." + key, LocaleLoader.getString("Console.Alchemy.InvalidRecipe", e.getMessage()));
            }
        }
    }

    private ItemStack loadIngredient(String ingredient) {
        String[] parts = ingredient.trim().split(":", -1);
        Material material = Material.getMaterial(parts[0].toUpperCase(Locale.ENGLISH));
        if (material == null || material == Material.AIR || parts.length > 2) {
            throw new IllegalArgumentException("Expected MATERIAL or MATERIAL:data");
        }

        short data = parts.length > 1 ? Short.parseShort(parts[1]) : 0;
        if (data < 0) {
            throw new IllegalArgumentException("Invalid ingredient data " + data);
        }
        return new ItemStack(material, 1, data);
    }

    private void warn(String path, String reason) {
        plugin.getLogger().warning(LocaleLoader.getString("Console.Config.PotionWarning", fileName, path, reason));
    }
}
