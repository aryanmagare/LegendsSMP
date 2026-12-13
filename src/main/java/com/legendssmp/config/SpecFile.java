package com.legendssmp.config;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * A content file such as techniques.yml. The bundled copy defines which entries exist; the server's
 * copy tunes them, and any value it leaves out keeps the bundled default.
 */
public record SpecFile(ConfigurationSection values, Set<String> ids) {

    public static SpecFile load(JavaPlugin plugin, String name, Consumer<String> warn) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
        YamlConfiguration user = YamlConfiguration.loadConfiguration(file);
        YamlConfiguration bundled = bundled(name);
        user.setDefaults(bundled);
        for (String key : user.getKeys(false)) {
            if (!bundled.contains(key)) {
                warn.accept(name + ": '" + key + "' is not a known entry and is ignored.");
            }
        }
        return new SpecFile(user, bundled.getKeys(false));
    }

    public static YamlConfiguration bundled(String name) {
        try (InputStream stream = SpecFile.class.getResourceAsStream("/" + name)) {
            if (stream == null) {
                throw new IllegalStateException("Missing bundled file " + name);
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return YamlConfiguration.loadConfiguration(reader);
            }
        } catch (IOException failed) {
            throw new IllegalStateException("Cannot read bundled file " + name, failed);
        }
    }
}
