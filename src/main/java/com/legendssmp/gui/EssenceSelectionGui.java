package com.legendssmp.gui;

import com.legendssmp.essence.Essence;
import com.legendssmp.profile.ProfileService;
import java.util.function.BiConsumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/** Choose one of the three essences, then confirm. The choice is permanent. */
public final class EssenceSelectionGui extends Menu {

    private final ProfileService profiles;
    private final BiConsumer<Player, Essence> onChosen;
    private Essence pending;

    public EssenceSelectionGui(ProfileService profiles, BiConsumer<Player, Essence> onChosen) {
        super(3, "Choose your essence");
        this.profiles = profiles;
        this.onChosen = onChosen;
    }

    @Override
    protected void render(Player viewer) {
        var profile = profiles.get(viewer.getUniqueId()).orElse(null);
        if (profile == null) {
            icon(13, Items.of(Material.CLOCK, "Your profile is still loading", NamedTextColor.GRAY));
            return;
        }
        if (profile.essence().isPresent()) {
            Essence chosen = profile.essence().get();
            icon(13, Items.of(chosen.icon(), "Your essence: " + chosen.displayName(), chosen.color(),
                    chosen.identity(), chosen.style()));
            return;
        }
        if (pending == null) {
            int slot = 11;
            for (Essence essence : Essence.values()) {
                button(slot, Items.of(essence.icon(), essence.displayName(), essence.color(),
                        essence.identity(), essence.style(), "Click to select"), () -> {
                            pending = essence;
                            draw(viewer);
                        });
                slot += 2;
            }
            return;
        }
        icon(13, Items.of(pending.icon(), pending.displayName(), pending.color(),
                pending.identity(), "This choice is permanent."));
        button(11, Items.of(Material.LIME_CONCRETE, "Confirm " + pending.displayName(), NamedTextColor.GREEN), () -> {
            if (profile.chooseEssence(pending)) {
                profiles.save(profile);
                viewer.closeInventory();
                viewer.sendMessage(Component.text("You now wield the " + pending.displayName() + " essence.",
                        pending.color()));
                viewer.playSound(viewer.getLocation(), pending.sound(), 1f, 1f);
                onChosen.accept(viewer, pending);
            }
        });
        button(15, Items.of(Material.RED_CONCRETE, "Back", NamedTextColor.RED), () -> {
            pending = null;
            draw(viewer);
        });
    }
}
