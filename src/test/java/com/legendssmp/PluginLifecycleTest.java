package com.legendssmp;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

/** Loads the plugin into a simulated server. This does not replace a run on a real Paper server. */
class PluginLifecycleTest {

    @BeforeEach
    void startServer() {
        MockBukkit.mock();
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void enablesWithDefaultSettingsThenDisables() {
        LegendsSMP plugin = MockBukkit.load(LegendsSMP.class);

        assertTrue(plugin.isEnabled());
        assertFalse(plugin.settings().debug());

        plugin.getServer().getPluginManager().disablePlugin(plugin);

        assertFalse(plugin.isEnabled());
    }
}
