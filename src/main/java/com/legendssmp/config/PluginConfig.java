package com.legendssmp.config;

import java.util.function.Consumer;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Validated view of config.yml. A bad value is reported and replaced by its default, so one
 * mistake in the file never stops the plugin from starting.
 */
public record PluginConfig(boolean debug) {

    public static final int CURRENT_VERSION = 1;

    public static PluginConfig load(ConfigurationSection source, Consumer<String> warn) {
        Object version = source.get("config-version");
        if (version != null && !version.equals(CURRENT_VERSION)) {
            warn.accept("config.yml: config-version is '" + version + "', expected " + CURRENT_VERSION
                    + ". Compare your settings with the default file.");
        }
        return new PluginConfig(flag(source, "debug", false, warn));
    }

    private static boolean flag(
            ConfigurationSection source, String path, boolean fallback, Consumer<String> warn) {
        Object value = source.get(path);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        warn.accept("config.yml: " + path + " must be true or false, got '" + value
                + "'. Using " + fallback + ".");
        return fallback;
    }
}
