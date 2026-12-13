package com.legendssmp.config;

import java.util.Set;
import java.util.function.Consumer;
import org.bukkit.configuration.ConfigurationSection;

/** Validated view of config.yml. One mistake in the file never stops the plugin from starting. */
public record PluginConfig(
        boolean debug,
        double maxEnergy,
        double energyPerSecond,
        int autosaveSeconds,
        boolean sidebar,
        String footer,
        int mobXp,
        int mobCoins,
        int playerKillXp,
        int repeatKillMinutes,
        Set<String> disabledWorlds,
        int guildCreateCost,
        int guildMaxMembers,
        int guildInviteSeconds,
        int bountyMinimum,
        int bountyExpiryHours,
        boolean bountyBlockSameAddress) {

    public static final int CURRENT_VERSION = 1;

    public static PluginConfig load(ConfigurationSection source, Consumer<String> warn) {
        Object version = source.get("config-version");
        if (version != null && !version.equals(CURRENT_VERSION)) {
            warn.accept("config.yml: config-version is '" + version + "', expected " + CURRENT_VERSION
                    + ". Compare your settings with the default file.");
        }
        ConfigReader in = new ConfigReader("config.yml", source, warn);
        return new PluginConfig(
                in.flag("debug", false),
                in.number("energy.max", 100, 1, 10_000),
                in.number("energy.per-second", 5, 0, 10_000),
                in.integer("saving.autosave-seconds", 60, 10, 3600),
                in.flag("hud.sidebar", true),
                in.text("hud.footer", "play.legendssmp.net"),
                in.integer("progression.mob-kill.xp", 10, 0, 100_000),
                in.integer("progression.mob-kill.coins", 2, 0, 100_000),
                in.integer("progression.player-kill.xp", 100, 0, 100_000),
                in.integer("progression.player-kill.repeat-minutes", 10, 0, 100_000),
                Set.copyOf(in.list("disabled-worlds")),
                in.integer("guild.create-cost", 1000, 0, 1_000_000_000),
                in.integer("guild.max-members", 30, 1, 1000),
                in.integer("guild.invite-seconds", 120, 10, 86_400),
                in.integer("bounty.minimum", 100, 1, 1_000_000_000),
                in.integer("bounty.expiry-hours", 72, 1, 8760),
                in.flag("bounty.block-same-address", true));
    }
}
