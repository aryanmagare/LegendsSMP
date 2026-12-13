package com.legendssmp.gui;

import com.legendssmp.profile.PlayerProfile;
import com.legendssmp.profile.ProfileService;
import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The hub: progress plus a button for each feature. */
public final class MainMenu extends Menu {

    /** A feature button. */
    public record Entry(Material icon, String name, String hint, java.util.function.Consumer<Player> open) {
    }

    private final ProfileService profiles;
    private final List<Entry> entries;

    public MainMenu(ProfileService profiles, List<Entry> entries) {
        super(3, "Legends SMP");
        this.profiles = profiles;
        this.entries = entries;
    }

    @Override
    protected void render(Player viewer) {
        profiles.get(viewer.getUniqueId()).ifPresent(profile -> icon(4,
                Items.of(Material.EXPERIENCE_BOTTLE, "Level " + profile.level(), NamedTextColor.GREEN,
                        "XP: " + profile.xp() + "/" + PlayerProfile.xpForNextLevel(profile.level()),
                        "Coins: " + profile.coins(),
                        "Essence: " + profile.essence().map(e -> e.displayName()).orElse("None"))));
        int slot = 10;
        for (Entry entry : entries) {
            button(slot++, Items.of(entry.icon(), entry.name(), NamedTextColor.GOLD, entry.hint()),
                    () -> entry.open().accept(viewer));
        }
    }
}
