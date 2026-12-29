package com.gmail.nossr50.config;

import com.gmail.nossr50.config.mods.ArmorConfigManager;
import com.gmail.nossr50.config.mods.BlockConfigManager;
import com.gmail.nossr50.config.mods.EntityConfigManager;
import com.gmail.nossr50.config.mods.ToolConfigManager;
import com.gmail.nossr50.config.skills.alchemy.PotionConfig;
import com.gmail.nossr50.config.skills.repair.RepairConfigManager;
import com.gmail.nossr50.config.skills.salvage.SalvageConfigManager;
import com.gmail.nossr50.config.treasure.TreasureConfig;
import com.gmail.nossr50.locale.Diagnostic;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.skills.child.ChildConfig;
import com.gmail.nossr50.skills.repair.repairables.Repairable;
import com.gmail.nossr50.skills.repair.repairables.RepairableManager;
import com.gmail.nossr50.skills.repair.repairables.SimpleRepairableManager;
import com.gmail.nossr50.skills.salvage.salvageables.Salvageable;
import com.gmail.nossr50.skills.salvage.salvageables.SalvageableManager;
import com.gmail.nossr50.skills.salvage.salvageables.SimpleSalvageableManager;
import com.gmail.nossr50.util.ModManager;
import java.util.ArrayList;
import java.util.List;

/** Builds the repair and salvage registries once, after validation and optional mod discovery. */
public final class GameConfiguration {
    private final RepairableManager repairableManager;
    private final SalvageableManager salvageableManager;

    public GameConfiguration(mcMMO plugin, ModManager modManager) {
        Config config = Config.getInstance();
        // Populate skill data before constructing any command handlers.
        TreasureConfig.getInstance();
        HiddenConfig.getInstance();
        AdvancedConfig.getInstance();
        PotionConfig.getInstance();
        new ChildConfig();

        List<Repairable> repairables = new ArrayList<Repairable>();
        List<Salvageable> salvageables = new ArrayList<Salvageable>();

        if (config.getToolModsEnabled()) {
            new ToolConfigManager(plugin);
        }

        if (config.getArmorModsEnabled()) {
            new ArmorConfigManager(plugin);
        }

        if (config.getBlockModsEnabled()) {
            new BlockConfigManager(plugin);
        }

        if (config.getEntityModsEnabled()) {
            new EntityConfigManager(plugin);
        }

        // Load repair configs, make manager, and register them at this time
        repairables.addAll(new RepairConfigManager(plugin).getLoadedRepairables());
        repairables.addAll(modManager.getLoadedRepairables());
        repairableManager = new SimpleRepairableManager(repairables.size());
        repairableManager.registerRepairables(repairables);

        // Load salvage configs, make manager and register them at this time
        SalvageConfigManager sManager = new SalvageConfigManager(plugin);
        salvageables.addAll(sManager.getLoadedSalvageables());
        salvageableManager = new SimpleSalvageableManager(salvageables.size());
        salvageableManager.registerSalvageables(salvageables);
    }

    public RepairableManager repairs() { return repairableManager; }
    public SalvageableManager salvage() { return salvageableManager; }

    public static void checkModConfigs(mcMMO plugin) {
        if (!Config.getInstance().getToolModsEnabled()) {
            plugin.getLogger().warning(Diagnostic.MODS_DISABLED.format("tool"));
            plugin.getLogger().info(Diagnostic.MODS_ENABLE.format("Mods.Tool_Mods_Enabled"));
        }

        if (!Config.getInstance().getArmorModsEnabled()) {
            plugin.getLogger().warning(Diagnostic.MODS_DISABLED.format("armor"));
            plugin.getLogger().info(Diagnostic.MODS_ENABLE.format("Mods.Armor_Mods_Enabled"));
        }

        if (!Config.getInstance().getBlockModsEnabled()) {
            plugin.getLogger().warning(Diagnostic.MODS_DISABLED.format("block"));
            plugin.getLogger().info(Diagnostic.MODS_ENABLE.format("Mods.Block_Mods_Enabled"));
        }

        if (!Config.getInstance().getEntityModsEnabled()) {
            plugin.getLogger().warning(Diagnostic.MODS_DISABLED.format("entity"));
            plugin.getLogger().info(Diagnostic.MODS_ENABLE.format("Mods.Entity_Mods_Enabled"));
        }
    }
}
