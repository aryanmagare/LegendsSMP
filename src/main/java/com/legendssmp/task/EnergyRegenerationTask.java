package com.legendssmp.task;

import com.legendssmp.config.PluginConfig;
import com.legendssmp.profile.ProfileService;
import java.util.function.Supplier;

/** Restores energy once a second. */
public final class EnergyRegenerationTask implements Runnable {

    private final ProfileService profiles;
    private final Supplier<PluginConfig> config;

    public EnergyRegenerationTask(ProfileService profiles, Supplier<PluginConfig> config) {
        this.profiles = profiles;
        this.config = config;
    }

    @Override
    public void run() {
        PluginConfig settings = config.get();
        profiles.online().forEach(profile ->
                profile.restoreEnergy(settings.energyPerSecond(), settings.maxEnergy()));
    }
}
