package com.gmail.nossr50.lifecycle;

import com.gmail.nossr50.config.Config;
import com.gmail.nossr50.listeners.BlockListener;
import com.gmail.nossr50.listeners.EntityListener;
import com.gmail.nossr50.listeners.InventoryListener;
import com.gmail.nossr50.listeners.PlayerListener;
import com.gmail.nossr50.listeners.SelfListener;
import com.gmail.nossr50.listeners.WorldListener;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.plugin.MCMMO;
import com.gmail.nossr50.skills.heads.HeadRewards;
import com.gmail.nossr50.skills.smelting.SmeltingManager;
import com.gmail.nossr50.util.ChimaeraWing;
import org.bukkit.Material;
import org.bukkit.plugin.PluginManager;

/** Keeps Bukkit registration and legacy recipe materials separate from the skill logic. */
public final class ServerBindings {
    private static final Material[] PICKAXES = { Material.DIAMOND_PICKAXE, Material.GOLD_PICKAXE,
            Material.IRON_PICKAXE, Material.STONE_PICKAXE, Material.WOOD_PICKAXE };
    private final mcMMO plugin;

    public ServerBindings(mcMMO plugin) {
        this.plugin = plugin;
    }

    public void reportIntegrations(boolean healthBar) {
        PluginManager plugins = plugin.getServer().getPluginManager();
        if (healthBar) plugin.getLogger().info(LocaleLoader.getString("Console.Plugin.HealthBar"));
        if (plugins.getPlugin("NoCheatPlus") != null && plugins.getPlugin("CompatNoCheatPlus") == null) {
            plugin.getLogger().warning(LocaleLoader.getString("Console.Plugin.CompatMissing"));
            plugin.getLogger().warning(LocaleLoader.getString("Console.Plugin.CompatWarning"));
        }
    }

    public HeadRewards register() {
        registerEvents();
        HeadRewards rewards = new HeadRewards(plugin);
        registerCustomRecipes();
        return rewards;
    }

    private void registerEvents() {
        PluginManager pluginManager = plugin.getServer().getPluginManager();

        // Register events
        pluginManager.registerEvents(new PlayerListener(plugin), plugin);
        pluginManager.registerEvents(new BlockListener(plugin), plugin);
        pluginManager.registerEvents(new EntityListener(plugin), plugin);
        pluginManager.registerEvents(new InventoryListener(plugin), plugin);
        pluginManager.registerEvents(new SelfListener(), plugin);
        pluginManager.registerEvents(new WorldListener(plugin), plugin);
    }

    private void registerCustomRecipes() {
        if (Config.getInstance().getChimaeraEnabled()) {
            plugin.getServer().addRecipe(ChimaeraWing.getChimaeraWingRecipe());
        }

        if (Config.getInstance().getFluxPickaxeEnabled()) {
            for (Material type : PICKAXES) {
                plugin.getServer().addRecipe(SmeltingManager.getFluxPickaxeRecipe(type));
            }
        }
    }
}
