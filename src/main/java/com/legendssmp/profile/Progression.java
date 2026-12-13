package com.legendssmp.profile;

import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/** The one way XP and coins are awarded, so every reward gives the same feedback. */
public final class Progression {

    private final ProfileService profiles;
    private final Consumer<Player> onLevelUp;

    public Progression(ProfileService profiles, Consumer<Player> onLevelUp) {
        this.profiles = profiles;
        this.onLevelUp = onLevelUp;
    }

    public void reward(Player player, long xp, long coins) {
        profiles.get(player.getUniqueId()).ifPresent(profile -> {
            if (coins > 0) {
                profile.deposit(coins);
            }
            if (xp > 0 && profile.addXp(xp) > 0) {
                player.sendMessage(Component.text("Level up! You are now level " + profile.level() + ".",
                        NamedTextColor.GREEN));
                player.playSound(player.getLocation(), "entity.player.levelup", 1f, 1f);
                onLevelUp.accept(Bukkit.getPlayer(player.getUniqueId()));
            }
        });
    }
}
