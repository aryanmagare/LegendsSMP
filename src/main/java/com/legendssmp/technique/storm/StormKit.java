package com.legendssmp.technique.storm;

import com.legendssmp.technique.CastContext;
import com.legendssmp.technique.Fx;
import com.legendssmp.technique.Statuses.Status;
import com.legendssmp.technique.Technique;
import com.legendssmp.technique.TechniqueRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** The Storm techniques: hit, Charge the target, then follow up. */
public final class StormKit {

    private static final double CHARGE_SECONDS = 5;

    private StormKit() {
    }

    public static void register(TechniqueRegistry registry) {
        registry.register("storm-dash", new StormDashTechnique());
        registry.register("arc-bolt", new ArcBolt());
        registry.register("volt-strike", StormKit::voltStrike);
        registry.register("tempest-leap", StormKit::tempestLeap);
        registry.register("chain-lightning", StormKit::chainLightning);
        registry.register("thunder-step", StormKit::thunderStep);
        registry.register("static-field", StormKit::staticField);
        registry.register("ball-lightning", StormKit::ballLightning);
        registry.register("overcharge", StormKit::overcharge);
        registry.register("judgement", StormKit::judgement);
    }

    private static void charge(CastContext c, LivingEntity target) {
        c.statuses().apply(target.getUniqueId(), Status.CHARGED, CHARGE_SECONDS);
    }

    private static boolean charged(CastContext c, LivingEntity target) {
        return c.statuses().has(target.getUniqueId(), Status.CHARGED);
    }

    private static Location chest(LivingEntity entity) {
        return entity.getLocation().add(0, 1, 0);
    }

    private static final class ArcBolt implements Technique {
        @Override
        public boolean cast(CastContext c) {
            LivingEntity target = c.combat().aimed(c.caster(), c.value("range"));
            if (target == null) {
                return false;
            }
            Fx.line(c.caster().getEyeLocation(), chest(target), Particle.ELECTRIC_SPARK);
            Fx.sound(target.getLocation(), "entity.lightning_bolt.impact", 1.6f);
            c.combat().damage(c.caster(), target, c.value("hearts"));
            charge(c, target);
            return true;
        }

        @Override
        public double cost(CastContext c) {
            return c.statuses().has(c.id(), Status.OVERCHARGE) ? c.spec().energy() / 2 : c.spec().energy();
        }
    }

    private static boolean voltStrike(CastContext c) {
        c.statuses().apply(c.id(), Status.VOLT, c.value("duration"));
        Fx.burst(chest(c.caster()), Particle.ELECTRIC_SPARK, 20, 0.4);
        Fx.sound(c.caster().getLocation(), "block.beacon.power_select", 2f);
        return true;
    }

    private static boolean tempestLeap(CastContext c) {
        Player player = c.caster();
        Vector forward = MovementMath.dashDirection(player.getLocation().getDirection())
                .setY(0).multiply(c.value("forward"));
        player.setVelocity(forward.setY(c.value("up")));
        c.statuses().apply(c.id(), Status.NO_FALL, 6);
        Fx.burst(player.getLocation(), Particle.CLOUD, 20, 0.5);
        Fx.sound(player.getLocation(), "entity.lightning_bolt.impact", 1.2f);
        return true;
    }

    private static boolean chainLightning(CastContext c) {
        LivingEntity first = c.combat().aimed(c.caster(), c.value("range"));
        if (first == null) {
            return false;
        }
        List<LivingEntity> struck = new ArrayList<>();
        Location from = c.caster().getEyeLocation();
        LivingEntity next = first;
        while (next != null) {
            struck.add(next);
            Fx.line(from, chest(next), Particle.ELECTRIC_SPARK);
            from = chest(next);
            double bonus = charged(c, next) ? c.value("bonus") : 0;
            c.combat().damage(c.caster(), next, c.value("hearts") + bonus);
            if (struck.size() == 3) {
                break;
            }
            Location origin = next.getLocation();
            next = c.combat().around(c.caster(), origin, c.value("jump")).stream()
                    .filter(entity -> !struck.contains(entity))
                    .min(Comparator.comparingDouble(entity -> entity.getLocation().distanceSquared(origin)))
                    .orElse(null);
        }
        Fx.sound(first.getLocation(), "entity.lightning_bolt.thunder", 1.5f);
        return true;
    }

    private static boolean thunderStep(CastContext c) {
        Player player = c.caster();
        LivingEntity aimed = c.combat().aimed(player, c.value("range"));
        LivingEntity target = aimed != null && charged(c, aimed) ? aimed
                : c.combat().around(player, player.getLocation(), c.value("range")).stream()
                        .filter(entity -> charged(c, entity))
                        .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(player.getLocation())))
                        .orElse(null);
        if (target == null) {
            return false;
        }
        Vector facing = target.getLocation().getDirection().setY(0);
        Location behind = target.getLocation().subtract(facing.multiply(1.5));
        if (!behind.getBlock().isPassable() || !behind.clone().add(0, 1, 0).getBlock().isPassable()) {
            behind = target.getLocation();
        }
        behind.setDirection(target.getLocation().toVector().subtract(behind.toVector()));
        Fx.line(chest(player), chest(target), Particle.ELECTRIC_SPARK);
        player.teleport(behind);
        c.statuses().consume(target.getUniqueId(), Status.CHARGED);
        Fx.sound(behind, "entity.lightning_bolt.impact", 2f);
        return true;
    }

    private static boolean staticField(CastContext c) {
        Player player = c.caster();
        c.effects().every(c.id(), c.spec().id(), c.ticks("duration"), 10, age -> {
            Fx.ring(player.getLocation(), c.value("radius"), Particle.ELECTRIC_SPARK);
            for (LivingEntity target : c.combat().around(player, player.getLocation(), c.value("radius"))) {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 30, 1));
                charge(c, target);
            }
        });
        Fx.sound(player.getLocation(), "block.beacon.activate", 1.8f);
        return true;
    }

    private static boolean ballLightning(CastContext c) {
        Player player = c.caster();
        Location orb = player.getEyeLocation();
        Vector step = orb.getDirection().multiply(c.value("speed"));
        Map<UUID, Integer> lastZap = new HashMap<>();
        int duration = c.ticks("duration");
        c.run(age -> {
            orb.add(step);
            if (!orb.getBlock().isPassable()) {
                return false;
            }
            Fx.burst(orb, Particle.ELECTRIC_SPARK, 8, 0.25);
            for (LivingEntity target : c.combat().around(player, orb.clone().subtract(0, 1, 0), 2)) {
                Integer previous = lastZap.get(target.getUniqueId());
                if (previous == null || age - previous >= 20) {
                    lastZap.put(target.getUniqueId(), age);
                    c.combat().damage(player, target, c.value("hearts"));
                }
            }
            return age < duration;
        });
        Fx.sound(orb, "entity.lightning_bolt.thunder", 2f);
        return true;
    }

    private static boolean overcharge(CastContext c) {
        c.caster().addPotionEffect(new PotionEffect(PotionEffectType.SPEED, c.ticks("duration"), 1));
        c.statuses().apply(c.id(), Status.OVERCHARGE, c.value("duration"));
        Fx.burst(chest(c.caster()), Particle.ELECTRIC_SPARK, 40, 0.6);
        Fx.sound(c.caster().getLocation(), "block.beacon.activate", 2f);
        return true;
    }

    private static boolean judgement(CastContext c) {
        Player player = c.caster();
        List<LivingEntity> targets = c.combat().around(player, player.getLocation(), c.value("radius")).stream()
                .filter(entity -> charged(c, entity))
                .toList();
        if (targets.isEmpty()) {
            return false;
        }
        Fx.sound(player.getLocation(), "block.beacon.power_select", 0.6f);
        c.run(age -> {
            if (age < 30) {
                targets.stream().filter(LivingEntity::isValid)
                        .forEach(target -> Fx.ring(target.getLocation(), 1.2, Particle.ELECTRIC_SPARK));
                return true;
            }
            for (LivingEntity target : targets) {
                if (target.isValid() && c.combat().canAffect(player, target)) {
                    target.getWorld().strikeLightningEffect(target.getLocation());
                    c.combat().damage(player, target, c.value("hearts"));
                    c.statuses().consume(target.getUniqueId(), Status.CHARGED);
                }
            }
            return false;
        });
        return true;
    }
}
