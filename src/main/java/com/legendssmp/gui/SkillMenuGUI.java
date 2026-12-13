package com.legendssmp.gui;

import com.legendssmp.essence.Essence;
import com.legendssmp.profile.PlayerProfile;
import com.legendssmp.profile.ProfileService;
import com.legendssmp.technique.TechniqueManager;
import com.legendssmp.technique.TechniqueSpec;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** The player's ten techniques, with unlock state. Clicking an unlocked one assigns it to a slot. */
public final class SkillMenuGUI extends Menu {

    private static final int[] SLOTS = {11, 12, 13, 14, 15, 20, 21, 22, 23, 24};

    private final ProfileService profiles;
    private final TechniqueManager techniques;

    public SkillMenuGUI(ProfileService profiles, TechniqueManager techniques) {
        super(4, "Techniques");
        this.profiles = profiles;
        this.techniques = techniques;
    }

    @Override
    protected void render(Player viewer) {
        PlayerProfile profile = profiles.get(viewer.getUniqueId()).orElse(null);
        Essence essence = profile == null ? null : profile.essence().orElse(null);
        if (essence == null) {
            icon(13, Items.of(Material.BARRIER, "Choose an essence first", NamedTextColor.RED, "Use /essence"));
            return;
        }
        icon(4, Items.of(essence.icon(), essence.displayName() + " techniques", essence.color(),
                "Swap-hands key: cast", "Sneak + scroll: change slot"));
        List<TechniqueSpec> specs = techniques.registry().of(essence);
        for (int i = 0; i < specs.size() && i < SLOTS.length; i++) {
            TechniqueSpec spec = specs.get(i);
            boolean unlocked = profile.level() >= spec.level();
            List<String> lore = new ArrayList<>();
            lore.add(spec.description());
            lore.add("Energy " + (int) spec.energy() + "  Cooldown " + (int) spec.cooldown() + "s");
            lore.add(unlocked ? "Click to assign to a slot" : "Unlocks at level " + spec.level());
            var item = Items.of(unlocked ? spec.icon() : Material.GRAY_DYE, spec.name(),
                    unlocked ? essence.color() : NamedTextColor.DARK_GRAY, lore);
            if (unlocked) {
                button(SLOTS[i], item, () -> new SlotSelectionGUI(profiles, techniques, spec).open(viewer));
            } else {
                icon(SLOTS[i], item);
            }
        }
    }
}
