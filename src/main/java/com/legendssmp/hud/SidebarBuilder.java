package com.legendssmp.hud;

import com.legendssmp.essence.Essence;
import com.legendssmp.profile.PlayerProfile;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

/** Turns a profile into sidebar lines. Holds no state. */
public final class SidebarBuilder {

    public static final Component TITLE =
            Component.text("LEGENDS SMP", NamedTextColor.GOLD).decorate(TextDecoration.BOLD);

    private SidebarBuilder() {
    }

    public static List<Component> build(PlayerProfile profile, long bounty, double maxEnergy, String footer) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.empty());
        lines.add(line("Level", String.valueOf(profile.level()), NamedTextColor.GREEN));
        lines.add(line("Energy", (int) profile.energy() + "/" + (int) maxEnergy, NamedTextColor.AQUA));
        lines.add(line("XP", profile.xp() + "/" + PlayerProfile.xpForNextLevel(profile.level()), NamedTextColor.YELLOW));
        lines.add(line("Coins", String.valueOf(profile.coins()), NamedTextColor.GOLD));
        lines.add(line("Bounty", String.valueOf(bounty), NamedTextColor.RED));
        lines.add(line("Essence", profile.essence().map(Essence::displayName).orElse("None"),
                profile.essence().map(Essence::color).orElse(NamedTextColor.GRAY)));
        lines.add(Component.empty());
        lines.add(Component.text(footer, NamedTextColor.GRAY));
        return lines;
    }

    private static Component line(String label, String value, TextColor color) {
        return Component.text(label + ": ", NamedTextColor.WHITE).append(Component.text(value, color));
    }
}
