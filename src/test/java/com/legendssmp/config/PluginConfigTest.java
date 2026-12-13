package com.legendssmp.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.configuration.MemoryConfiguration;
import org.junit.jupiter.api.Test;

class PluginConfigTest {

    private final List<String> warnings = new ArrayList<>();
    private final MemoryConfiguration source = new MemoryConfiguration();

    @Test
    void readsValidSettingsWithoutWarnings() {
        source.set("config-version", PluginConfig.CURRENT_VERSION);
        source.set("debug", true);

        assertTrue(PluginConfig.load(source, warnings::add).debug());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void usesDefaultsForMissingSettings() {
        PluginConfig config = PluginConfig.load(source, warnings::add);
        assertFalse(config.debug());
        assertEquals(100, config.maxEnergy());
        assertTrue(warnings.isEmpty());
    }

    @Test
    void replacesBadValuesWithDefaultsAndWarns() {
        source.set("debug", "sometimes");
        source.set("energy.max", -5);

        PluginConfig config = PluginConfig.load(source, warnings::add);

        assertFalse(config.debug());
        assertEquals(100, config.maxEnergy());
        assertEquals(2, warnings.size());
    }

    @Test
    void warnsAboutUnexpectedConfigVersion() {
        source.set("config-version", 99);

        PluginConfig.load(source, warnings::add);

        assertEquals(1, warnings.size());
    }
}
