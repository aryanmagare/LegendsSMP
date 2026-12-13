package com.legendssmp.profile;

import com.destroystokyo.paper.event.player.PlayerConnectionCloseEvent;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** Connects the profile lifecycle to login, join and quit. */
public final class ProfileListener implements Listener {

    private final ProfileService profiles;
    private final Logger logger;

    public ProfileListener(ProfileService profiles, Logger logger) {
        this.profiles = profiles;
        this.logger = logger;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }
        try {
            profiles.preload(event.getUniqueId(), event.getName());
        } catch (RuntimeException failed) {
            // Letting the player in with a blank profile would overwrite their real one.
            logger.log(Level.SEVERE, "Could not load data for " + event.getName(), failed);
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    Component.text("Your data could not be loaded. Please try again shortly."));
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        profiles.join(event.getPlayer().getUniqueId(), event.getPlayer().getName());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        profiles.quit(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onConnectionClose(PlayerConnectionCloseEvent event) {
        profiles.discard(event.getPlayerUniqueId());
    }
}
