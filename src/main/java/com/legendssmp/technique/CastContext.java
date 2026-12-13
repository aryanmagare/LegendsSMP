package com.legendssmp.technique;

import com.legendssmp.profile.PlayerProfile;
import java.util.UUID;
import org.bukkit.entity.Player;

/** Everything one cast needs. */
public record CastContext(Player caster, PlayerProfile profile, TechniqueSpec spec, Toolkit kit) {

    public double value(String key) {
        return spec.value(key);
    }

    /** A value given in seconds, as server ticks. */
    public int ticks(String key) {
        return (int) Math.round(spec.value(key) * 20);
    }

    public UUID id() {
        return caster.getUniqueId();
    }

    public Combat combat() {
        return kit.combat();
    }

    public Effects effects() {
        return kit.effects();
    }

    public Statuses statuses() {
        return kit.statuses();
    }

    /** Runs a multi-tick effect. While it runs, this technique cannot be cast again. */
    public void run(Effects.Effect effect) {
        kit.effects().add(id(), spec.id(), effect);
    }
}
