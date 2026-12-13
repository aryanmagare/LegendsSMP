package com.legendssmp.technique;

import com.legendssmp.config.ConfigReader;
import com.legendssmp.config.SpecFile;
import com.legendssmp.essence.Essence;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/** A technique's configurable definition. */
public record TechniqueSpec(String id, String name, Essence essence, String description, Material icon,
        double energy, double cooldown, int level, boolean movement, Map<String, Double> values) {

    /** A technique-specific number, such as "hearts" or "range". */
    public double value(String key) {
        Double value = values.get(key);
        if (value == null) {
            throw new IllegalStateException("techniques.yml: " + id + " has no '" + key + "'");
        }
        return value;
    }

    private static final java.util.Set<String> COMMON = java.util.Set.of(
            "essence", "name", "icon", "description", "energy", "cooldown", "level", "movement");

    public static Map<String, TechniqueSpec> load(SpecFile file, Consumer<String> warn) {
        Map<String, TechniqueSpec> specs = new LinkedHashMap<>();
        ConfigReader in = new ConfigReader("techniques.yml", file.values(), warn);
        ConfigurationSection defaults = file.values().getDefaultSection();
        for (String id : file.ids()) {
            ConfigurationSection bundled = defaults == null
                    ? file.values().getConfigurationSection(id) : defaults.getConfigurationSection(id);
            Map<String, Double> values = new HashMap<>();
            for (String key : bundled.getKeys(false)) {
                if (!COMMON.contains(key)) {
                    values.put(key, in.number(id + "." + key, bundled.getDouble(key), 0, 10_000));
                }
            }
            Material icon = Material.matchMaterial(in.text(id + ".icon", bundled.getString("icon")));
            specs.put(id, new TechniqueSpec(id,
                    in.text(id + ".name", bundled.getString("name")),
                    Essence.parse(bundled.getString("essence")).orElseThrow(),
                    in.text(id + ".description", bundled.getString("description")),
                    icon == null ? Material.PAPER : icon,
                    in.number(id + ".energy", bundled.getDouble("energy"), 0, 10_000),
                    in.number(id + ".cooldown", bundled.getDouble("cooldown"), 0, 86_400),
                    in.integer(id + ".level", bundled.getInt("level"), 1, 1000),
                    bundled.getBoolean("movement", false),
                    Map.copyOf(values)));
        }
        return specs;
    }
}
