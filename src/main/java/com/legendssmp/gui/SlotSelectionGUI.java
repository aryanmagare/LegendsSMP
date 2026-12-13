package com.legendssmp.gui;

import com.legendssmp.profile.PlayerProfile;
import com.legendssmp.profile.ProfileService;
import com.legendssmp.technique.TechniqueManager;
import com.legendssmp.technique.TechniqueSpec;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Choose which of the four slots holds a technique. */
public final class SlotSelectionGUI extends Menu {

    private final ProfileService profiles;
    private final TechniqueManager techniques;
    private final TechniqueSpec chosen;

    public SlotSelectionGUI(ProfileService profiles, TechniqueManager techniques, TechniqueSpec chosen) {
        super(3, "Choose a slot");
        this.profiles = profiles;
        this.techniques = techniques;
        this.chosen = chosen;
    }

    @Override
    protected void render(Player viewer) {
        PlayerProfile profile = profiles.get(viewer.getUniqueId()).orElse(null);
        if (profile == null) {
            return;
        }
        icon(4, Items.of(chosen.icon(), chosen.name(), chosen.essence().color(), chosen.description()));
        for (int slot = 0; slot < PlayerProfile.SLOTS; slot++) {
            int index = slot;
            var current = profile.slot(slot).flatMap(techniques.registry()::spec);
            button(10 + slot * 2, Items.of(current.map(TechniqueSpec::icon).orElse(Material.GLASS_PANE),
                    "Slot " + (slot + 1), NamedTextColor.GOLD,
                    current.map(TechniqueSpec::name).orElse("Empty"), "Click to put " + chosen.name() + " here"),
                    () -> {
                        // Checked again here: the profile may have changed since the menu opened.
                        if (profile.essence().orElse(null) == chosen.essence() && profile.level() >= chosen.level()) {
                            profile.assign(index, chosen.id());
                            profiles.save(profile);
                        }
                        draw(viewer);
                    });
        }
        button(22, Items.of(Material.ARROW, "Back", NamedTextColor.WHITE),
                () -> new SkillMenuGUI(profiles, techniques).open(viewer));
    }
}
