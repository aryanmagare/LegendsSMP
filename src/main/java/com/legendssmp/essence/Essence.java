package com.legendssmp.essence;

import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;

/** The three essences. V1 has exactly these three. */
public enum Essence {
    STORM("Storm", NamedTextColor.AQUA, Material.LIGHTNING_ROD, "entity.lightning_bolt.thunder",
            "Speed, lightning and precision.", "Land a hit, then follow up fast."),
    VOID("Void", NamedTextColor.DARK_PURPLE, Material.ENDER_EYE, "entity.enderman.teleport",
            "Space, disruption and control.", "Set up rifts, then strike."),
    DRAGON("Dragon", NamedTextColor.GOLD, Material.DRAGON_HEAD, "entity.ender_dragon.growl",
            "Power, force and dominance.", "Commit to slow, heavy attacks.");

    private final String displayName;
    private final NamedTextColor color;
    private final Material icon;
    private final String sound;
    private final String identity;
    private final String style;

    Essence(String displayName, NamedTextColor color, Material icon, String sound, String identity, String style) {
        this.displayName = displayName;
        this.color = color;
        this.icon = icon;
        this.sound = sound;
        this.identity = identity;
        this.style = style;
    }

    public String displayName() {
        return displayName;
    }

    public NamedTextColor color() {
        return color;
    }

    public Material icon() {
        return icon;
    }

    /** Sound key played when the essence is chosen. */
    public String sound() {
        return sound;
    }

    public String identity() {
        return identity;
    }

    public String style() {
        return style;
    }

    public static Optional<Essence> parse(String value) {
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(valueOf(value.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            return Optional.empty();
        }
    }
}
