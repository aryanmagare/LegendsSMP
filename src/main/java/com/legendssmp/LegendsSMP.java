package com.legendssmp;

import com.legendssmp.config.PluginConfig;
import org.bukkit.plugin.java.JavaPlugin;

/** Plugin entry point. Services will be created here, in dependency order, as they are added. */
public class LegendsSMP extends JavaPlugin {

    private PluginConfig settings;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        settings = PluginConfig.load(getConfig(), getLogger()::warning);
        getLogger().info("Enabled" + (settings.debug() ? " (debug mode)" : ""));
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabled");
    }

    public PluginConfig settings() {
        return settings;
    }
}
