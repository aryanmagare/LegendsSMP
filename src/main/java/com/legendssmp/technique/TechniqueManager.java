package com.legendssmp.technique;

import com.legendssmp.config.PluginConfig;
import com.legendssmp.profile.PlayerProfile;
import com.legendssmp.profile.ProfileService;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/** The only way a technique is activated: validates, runs it, then charges energy and cooldown. */
public final class TechniqueManager {

    /** Why a cast did or did not happen. */
    public enum Outcome {
        CAST(""),
        NOT_ALLOWED("You cannot use abilities here."),
        UNAVAILABLE("That technique is not available to you."),
        LOCKED("You have not unlocked that technique yet."),
        SILENCED("You are silenced."),
        ANCHORED("You are pinned in place."),
        ON_COOLDOWN("Still on cooldown."),
        ALREADY_ACTIVE("Already active."),
        NO_ENERGY("Not enough energy."),
        NO_TARGET("No valid target.");

        private final String message;

        Outcome(String message) {
            this.message = message;
        }

        public String message() {
            return message;
        }
    }

    private final TechniqueRegistry registry;
    private final Toolkit kit;
    private final Cooldowns cooldowns;
    private final ProfileService profiles;
    private final Supplier<PluginConfig> config;
    private final Logger logger;

    public TechniqueManager(TechniqueRegistry registry, Toolkit kit, Cooldowns cooldowns, ProfileService profiles,
            Supplier<PluginConfig> config, Logger logger) {
        this.registry = registry;
        this.kit = kit;
        this.cooldowns = cooldowns;
        this.profiles = profiles;
        this.config = config;
        this.logger = logger;
    }

    /** Whether this player may use abilities at all right now. */
    public boolean abilitiesAllowed(Player player) {
        return player.isOnline() && !player.isDead() && player.getGameMode() != GameMode.SPECTATOR
                && player.hasPermission("legendssmp.use")
                && !config.get().disabledWorlds().contains(player.getWorld().getName());
    }

    public Outcome cast(Player player, String id) {
        PlayerProfile profile = profiles.get(player.getUniqueId()).orElse(null);
        TechniqueSpec spec = registry.spec(id).orElse(null);
        if (!abilitiesAllowed(player)) {
            return Outcome.NOT_ALLOWED;
        }
        if (profile == null || spec == null || profile.essence().orElse(null) != spec.essence()) {
            return Outcome.UNAVAILABLE;
        }
        if (profile.level() < spec.level()) {
            return Outcome.LOCKED;
        }
        if (kit.statuses().has(player.getUniqueId(), Statuses.Status.SILENCED)) {
            return Outcome.SILENCED;
        }
        if (spec.movement() && kit.statuses().has(player.getUniqueId(), Statuses.Status.ANCHORED)) {
            return Outcome.ANCHORED;
        }
        if (cooldowns.remaining(player.getUniqueId(), id) > 0) {
            return Outcome.ON_COOLDOWN;
        }
        if (kit.effects().isRunning(player.getUniqueId(), id)) {
            return Outcome.ALREADY_ACTIVE;
        }
        Technique behavior = registry.behavior(id);
        CastContext context = new CastContext(player, profile, spec, kit);
        double cost = behavior.cost(context);
        if (profile.energy() < cost) {
            return Outcome.NO_ENERGY;
        }
        try {
            if (!behavior.cast(context)) {
                return Outcome.NO_TARGET;
            }
        } catch (RuntimeException failed) {
            logger.log(Level.SEVERE, "Technique " + id + " failed for " + player.getName(), failed);
            kit.effects().cancel(player.getUniqueId(), id);
            return Outcome.NO_TARGET;
        }
        profile.spendEnergy(cost);
        cooldowns.start(player.getUniqueId(), id, spec.cooldown());
        if (config.get().debug()) {
            logger.info(player.getName() + " cast " + id);
        }
        return Outcome.CAST;
    }

    public void castSelected(Player player) {
        profiles.get(player.getUniqueId()).ifPresent(profile -> {
            Optional<String> id = profile.slot(profile.selectedSlot());
            if (id.isEmpty()) {
                player.sendActionBar(Component.text("No technique in this slot. Use /skills.", NamedTextColor.GRAY));
                return;
            }
            Outcome outcome = cast(player, id.get());
            if (outcome != Outcome.CAST) {
                player.sendActionBar(Component.text(outcome.message(), NamedTextColor.RED));
            }
        });
    }

    /** Puts newly unlocked techniques into empty slots. Never moves what the player arranged. */
    public void fillSlots(PlayerProfile profile) {
        profile.essence().ifPresent(essence -> {
            for (TechniqueSpec spec : registry.of(essence)) {
                if (spec.level() > profile.level() || assigned(profile, spec.id())) {
                    continue;
                }
                for (int slot = 0; slot < PlayerProfile.SLOTS; slot++) {
                    if (profile.slot(slot).isEmpty()) {
                        profile.assign(slot, spec.id());
                        break;
                    }
                }
            }
            if (profile.slot(profile.selectedSlot()).isEmpty()) {
                profile.cycleSlot(1);
            }
        });
    }

    private boolean assigned(PlayerProfile profile, String id) {
        for (int slot = 0; slot < PlayerProfile.SLOTS; slot++) {
            if (profile.slot(slot).filter(id::equals).isPresent()) {
                return true;
            }
        }
        return false;
    }

    /** The action bar line showing the selected technique. */
    public Optional<Component> status(PlayerProfile profile) {
        return profile.slot(profile.selectedSlot()).flatMap(registry::spec)
                .filter(spec -> profile.essence().orElse(null) == spec.essence())
                .map(spec -> {
                    double wait = cooldowns.remaining(profile.id(), spec.id());
                    return Component.text("[" + (profile.selectedSlot() + 1) + "] " + spec.name() + "  ",
                                    spec.essence().color())
                            .append(wait > 0
                                    ? Component.text((int) Math.ceil(wait) + "s", NamedTextColor.GRAY)
                                    : Component.text("ready", NamedTextColor.GREEN));
                });
    }

    public TechniqueRegistry registry() {
        return registry;
    }

    public Cooldowns cooldowns() {
        return cooldowns;
    }

    public Toolkit kit() {
        return kit;
    }
}
