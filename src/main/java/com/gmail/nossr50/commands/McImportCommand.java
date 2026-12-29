package com.gmail.nossr50.commands;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.regex.Pattern;
import java.util.ArrayList;
import java.util.HashMap;

import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.datatypes.skills.ModConfigType;
import com.gmail.nossr50.util.Misc;
import com.gmail.nossr50.util.SafeFiles;

public class McImportCommand implements CommandExecutor {
    int fileAmount;

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        switch (args.length) {
            case 0:
                importModConfig();
                return true;

            default:
                return false;
        }
    }

    private static final Pattern MATERIAL_NAME = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9_.-]*");

    static String materialFromLine(String line) {
        int marker = line.indexOf("material ");
        if (marker < 0) return null;
        int start = marker + "material ".length();
        int end = line.indexOf(" with", start);
        if (end <= start) return null;
        String material = line.substring(start, end).trim();
        return MATERIAL_NAME.matcher(material).matches() ? material : null;
    }

    public boolean importModConfig() {
        Path directory = new File(MCMMO.getModDirectory()).toPath();
        Path input = directory.resolve("import").resolve("import.log");
        Path output = directory.resolve("output");
        MCMMO.p.getLogger().info(LocaleLoader.getString("Console.Import.Starting"));
        fileAmount = 0;
        Map<ModConfigType, Set<String>> materials = new EnumMap<>(ModConfigType.class);
        try (BufferedReader reader = Files.newBufferedReader(input, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null) {
                String material = materialFromLine(line);
                if (material == null) continue;
                materials.computeIfAbsent(ModConfigType.getModConfigType(material), key -> new LinkedHashSet<>()).add(material);
            }
        } catch (NoSuchFileException e) {
            MCMMO.p.getLogger().warning(LocaleLoader.getString("Console.Import.MissingFile", input));
            MCMMO.p.getLogger().warning(LocaleLoader.getString("Console.Import.CopyLog", input.getParent()));
            return false;
        } catch (IOException e) {
            MCMMO.p.getLogger().log(Level.SEVERE, e.getMessage(), e);
            return false;
        }

        try {
            Files.createDirectories(output);
            if (Files.isSymbolicLink(output)) throw new IOException(output.toString());
        } catch (IOException e) {
            MCMMO.p.getLogger().log(Level.SEVERE, LocaleLoader.getString("Console.Import.CreateFolder", output), e);
            return false;
        }

        for (Map.Entry<ModConfigType, Set<String>> entry : materials.entrySet()) {
            HashMap<String, ArrayList<String>> byMod = new HashMap<>();
            for (String material : entry.getValue()) {
                byMod.computeIfAbsent(Misc.getModName(material), key -> new ArrayList<>()).add(material);
            }
            if (!createOutput(output, entry.getKey(), byMod)) return false;
        }
        MCMMO.p.getLogger().info(LocaleLoader.getString("Console.Import.Complete", String.valueOf(fileAmount)));
        return true;
    }

    private boolean createOutput(Path directory, ModConfigType modConfigType, HashMap<String, ArrayList<String>> materialNames) {
        String type = modConfigType.name().toLowerCase(java.util.Locale.ROOT);
        for (String modName : materialNames.keySet()) {
            Path output = directory.resolve(modName + "." + type + ".yml");
            MCMMO.p.getLogger().info(LocaleLoader.getString("Console.Import.Creating", output.getFileName()));
            if (!directory.equals(output.getParent()) || Files.isSymbolicLink(output)) {
                MCMMO.p.getLogger().severe(LocaleLoader.getString("Console.Import.DeleteFile", output));
                return false;
            }
            try {
                byte[] original = SafeFiles.readIfExists(output);
                StringBuilder writer = new StringBuilder();
                HashMap<String, ArrayList<String>> configSections = getConfigSections(modConfigType, modName, materialNames);

                if (configSections == null) {
                    MCMMO.p.getLogger().severe(LocaleLoader.getString("Console.Import.UnknownType", type));
                    return false;
                }

                for (String configSection : configSections.keySet()) {
                    if (configSection.equals("UNIDENTIFIED")) {
                        writer.append("# This isn't a valid config section and all materials in this category need to be").append("\r\n");
                        writer.append("# copy and pasted to a valid section of this config file.").append("\r\n");
                    }
                    writer.append(configSection).append(":").append("\r\n");
                    for (String line : configSections.get(configSection)) {
                        writer.append(line).append("\r\n");
                    }
                    writer.append("\r\n");
                }

                SafeFiles.writeIfUnchanged(output, original, writer.toString().getBytes(StandardCharsets.UTF_8));
                fileAmount++;
            } catch (IOException e) {
                MCMMO.p.getLogger().log(Level.SEVERE, LocaleLoader.getString("Console.Import.CreateFile", output), e);
                return false;
            }
        }
        return true;
    }

    private HashMap<String, ArrayList<String>> getConfigSections(ModConfigType type, String modName, HashMap<String, ArrayList<String>> materialNames) {
        switch (type) {
            case BLOCKS:
                return getConfigSectionsBlocks(modName, materialNames);
            case TOOLS:
                return getConfigSectionsTools(modName, materialNames);
            case ARMOR:
                return getConfigSectionsArmor(modName, materialNames);
            case UNKNOWN:
                return getConfigSectionsUnknown(modName, materialNames);
        }

        return null;
    }

    private HashMap<String, ArrayList<String>> getConfigSectionsBlocks(String modName, HashMap<String, ArrayList<String>> materialNames) {
        HashMap<String, ArrayList<String>> configSections = new HashMap<String, ArrayList<String>>();

        // Go through all the materials and categorise them under a skill
        for (String materialName : materialNames.get(modName)) {
            String skillName = "UNIDENTIFIED";
            if (materialName.contains("ORE")) {
                skillName = "Mining";
            }
            else if (materialName.contains("LOG") || materialName.contains("LEAVES")) {
                skillName = "Woodcutting";
            }
            else if (materialName.contains("GRASS") || materialName.contains("FLOWER") || materialName.contains("CROP")) {
                skillName = "Herbalism";
            }
            else if (materialName.contains("DIRT") || materialName.contains("SAND")) {
                skillName = "Excavation";
            }

            if (!configSections.containsKey(skillName)) {
                configSections.put(skillName, new ArrayList<String>());
            }

            ArrayList<String> skillContents = configSections.get(skillName);
            skillContents.add("    " + materialName + "|0:");
            skillContents.add("    " + "    " + "XP_Gain: 99");
            skillContents.add("    " + "    " + "Double_Drops_Enabled: true");

            if (skillName.equals("Mining")) {
                skillContents.add("    " + "    " + "Smelting_XP_Gain: 9");
            }
            else if (skillName.equals("Woodcutting")) {
                skillContents.add("    " + "    " + "Is_Log: " + materialName.contains("LOG"));
            }
        }

        return configSections;
    }

    private HashMap<String, ArrayList<String>> getConfigSectionsTools(String modName, HashMap<String, ArrayList<String>> materialNames) {
        HashMap<String, ArrayList<String>> configSections = new HashMap<String, ArrayList<String>>();

        // Go through all the materials and categorise them under a tool type
        for (String materialName : materialNames.get(modName)) {
            String toolType = "UNIDENTIFIED";
            if (materialName.contains("PICKAXE")) {
                toolType = "Pickaxes";
            }
            else if (materialName.contains("AXE")) {
                toolType = "Axes";
            }
            else if (materialName.contains("BOW")) {
                toolType = "Bows";
            }
            else if (materialName.contains("HOE")) {
                toolType = "Hoes";
            }
            else if (materialName.contains("SHOVEL") || materialName.contains("SPADE")) {
                toolType = "Shovels";
            }
            else if (materialName.contains("SWORD")) {
                toolType = "Swords";
            }

            if (!configSections.containsKey(toolType)) {
                configSections.put(toolType, new ArrayList<String>());
            }

            ArrayList<String> skillContents = configSections.get(toolType);
            skillContents.add("    " + materialName + ":");
            skillContents.add("    " + "    " + "XP_Modifier: 1.0");
            skillContents.add("    " + "    " + "Tier: 1");
            skillContents.add("    " + "    " + "Ability_Enabled: true");
            addRepairableLines(materialName, skillContents);
        }

        return configSections;
    }

    private HashMap<String, ArrayList<String>> getConfigSectionsArmor(String modName, HashMap<String, ArrayList<String>> materialNames) {
        HashMap<String, ArrayList<String>> configSections = new HashMap<String, ArrayList<String>>();

        // Go through all the materials and categorise them under an armor type
        for (String materialName : materialNames.get(modName)) {
            String toolType = "UNIDENTIFIED";
            if (materialName.contains("BOOT") || materialName.contains("SHOE")) {
                toolType = "Boots";
            }
            else if (materialName.contains("CHESTPLATE") || materialName.contains("CHEST")) {
                toolType = "Chestplates";
            }
            else if (materialName.contains("HELM") || materialName.contains("HAT")) {
                toolType = "Helmets";
            }
            else if (materialName.contains("LEGGINGS") || materialName.contains("LEGS") || materialName.contains("PANTS")) {
                toolType = "Leggings";
            }

            if (!configSections.containsKey(toolType)) {
                configSections.put(toolType, new ArrayList<String>());
            }

            ArrayList<String> skillContents = configSections.get(toolType);
            skillContents.add("    " + materialName + ":");
            addRepairableLines(materialName, skillContents);
        }

        return configSections;
    }

    private void addRepairableLines(String materialName, ArrayList<String> skillContents) {
        skillContents.add("    " + "    " + "Repairable: true");
        skillContents.add("    " + "    " + "Repair_Material: REPAIR_MATERIAL_NAME");
        skillContents.add("    " + "    " + "Repair_Material_Data_Value: 0");
        skillContents.add("    " + "    " + "Repair_Material_Quantity: 9");
        skillContents.add("    " + "    " + "Repair_Material_Pretty_Name: Repair Item Name");
        skillContents.add("    " + "    " + "Repair_MinimumLevel: 0");
        skillContents.add("    " + "    " + "Repair_XpMultiplier: 1.0");

        Material material = Material.matchMaterial(materialName);
        short durability = (material == null) ? (short) 9999 : material.getMaxDurability();
        skillContents.add("    " + "    " + "Durability: " + ((durability > 0) ? durability : (short) 9999));
    }

    private HashMap<String, ArrayList<String>> getConfigSectionsUnknown(String modName, HashMap<String, ArrayList<String>> materialNames) {
        HashMap<String, ArrayList<String>> configSections = new HashMap<String, ArrayList<String>>();

        // Go through all the materials and print them
        for (String materialName : materialNames.get(modName)) {
            String configKey = "UNIDENTIFIED";

            if (!configSections.containsKey(configKey)) {
                configSections.put(configKey, new ArrayList<String>());
            }

            ArrayList<String> skillContents = configSections.get(configKey);
            skillContents.add("    " + materialName);
        }

        return configSections;
    }
}
