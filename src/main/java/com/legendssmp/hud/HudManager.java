package com.legendssmp.hud;

import com.legendssmp.config.PluginConfig;
import com.legendssmp.profile.PlayerProfile;
import com.legendssmp.profile.ProfileService;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToLongFunction;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

/** Draws the sidebar and action bar. Runs as a task twice a second. */
public final class HudManager implements Runnable, Listener {

    private final ProfileService profiles;
    private final Supplier<PluginConfig> config;
    private final SidebarManager sidebars = new SidebarManager();
    private ToLongFunction<UUID> bounty = id -> 0;
    private Function<PlayerProfile, Optional<Component>> actionBar = profile -> Optional.empty();

    public HudManager(ProfileService profiles, Supplier<PluginConfig> config) {
        this.profiles = profiles;
        this.config = config;
    }

    public void bountySource(ToLongFunction<UUID> source) {
        bounty = source;
    }

    public void actionBarSource(Function<PlayerProfile, Optional<Component>> source) {
        actionBar = source;
    }

    @Override
    public void run() {
        Bukkit.getOnlinePlayers().forEach(this::refresh);
    }

    public void refresh(Player player) {
        profiles.get(player.getUniqueId()).ifPresent(profile -> {
            PluginConfig settings = config.get();
            if (settings.sidebar()) {
                sidebars.show(player, SidebarBuilder.build(profile, bounty.applyAsLong(player.getUniqueId()),
                        settings.maxEnergy(), settings.footer()));
            } else {
                sidebars.remove(player);
            }
            actionBar.apply(profile).ifPresent(player::sendActionBar);
        });
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sidebars.remove(event.getPlayer());
    }

    public void close() {
        Bukkit.getOnlinePlayers().forEach(sidebars::remove);
    }

    public SidebarManager sidebars() {
        return sidebars;
    }
}
