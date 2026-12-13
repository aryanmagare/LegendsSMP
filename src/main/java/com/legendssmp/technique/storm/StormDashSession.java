package com.legendssmp.technique.storm;

import com.legendssmp.technique.CastContext;
import com.legendssmp.technique.Combat;
import com.legendssmp.technique.Effects;
import com.legendssmp.technique.Fx;
import com.legendssmp.technique.Statuses.Status;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** One dash: charge, launch, dash, impact, recovery. It changes only the player's velocity. */
public final class StormDashSession implements Effects.Effect {

    enum Phase {
        CHARGE, DASH, RECOVERY
    }

    private static final int RECOVERY_TICKS = 4;

    private final CastContext context;
    private final StormDashConfig config;
    private final CollisionDetector collisions;
    private final Set<UUID> struck = new HashSet<>();
    private final World world;
    private Phase phase = Phase.CHARGE;
    private int ticks;
    private Vector direction;
    private Location last;

    public StormDashSession(CastContext context, StormDashConfig config) {
        this.context = context;
        this.config = config;
        this.collisions = new CollisionDetector(context.combat());
        this.world = context.caster().getWorld();
    }

    @Override
    public boolean tick(int age) {
        Player player = context.caster();
        if (!player.isOnline() || player.isDead() || !player.getWorld().equals(world)) {
            return false;
        }
        return switch (phase) {
            case CHARGE -> charge(player);
            case DASH -> dash(player);
            case RECOVERY -> ++ticks < RECOVERY_TICKS;
        };
    }

    private boolean charge(Player player) {
        Fx.burst(player.getLocation().add(0, 1, 0), Particle.ELECTRIC_SPARK, 6, 0.4);
        if (++ticks < config.chargeTicks()) {
            return true;
        }
        direction = MovementMath.dashDirection(player.getLocation().getDirection());
        last = player.getLocation();
        context.statuses().apply(player.getUniqueId(), Status.NO_FALL, 2);
        Fx.sound(last, "entity.lightning_bolt.thunder", 1.8f);
        phase = Phase.DASH;
        ticks = 0;
        return true;
    }

    private boolean dash(Player player) {
        Location now = player.getLocation();
        for (LivingEntity target : collisions.hits(player, last, now)) {
            if (struck.add(target.getUniqueId())) {
                impact(player, target);
            }
        }
        last = now;
        if (++ticks > MovementMath.dashTicks(config.distance(), config.speed())
                || collisions.wallAhead(now, direction)) {
            player.setVelocity(new Vector(0, 0, 0));
            phase = Phase.RECOVERY;
            ticks = 0;
            return true;
        }
        player.setVelocity(direction.clone().multiply(config.speed()));
        Fx.burst(now.clone().add(0, 1, 0), Particle.ELECTRIC_SPARK, 10, 0.3);
        return true;
    }

    private void impact(Player player, LivingEntity target) {
        context.combat().damage(player, target, config.hearts());
        Combat.push(target, player.getLocation(), config.knockback(), 0.35);
        Fx.burst(target.getLocation().add(0, 1, 0), Particle.CRIT, 12, 0.3);
    }
}
