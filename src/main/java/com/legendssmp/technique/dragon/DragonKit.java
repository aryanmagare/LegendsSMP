package com.legendssmp.technique.dragon;

import com.legendssmp.technique.CastContext;
import com.legendssmp.technique.Combat;
import com.legendssmp.technique.Fx;
import com.legendssmp.technique.Statuses.Status;
import com.legendssmp.technique.TechniqueRegistry;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleConsumer;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/** The Dragon techniques: heavy, telegraphed and hard to stop. Nothing here harms blocks. */
public final class DragonKit {

    private DragonKit() {
    }

    public static void register(TechniqueRegistry registry) {
        registry.register("claw-rend", DragonKit::clawRend);
        registry.register("dragon-breath", DragonKit::dragonBreath);
        registry.register("scale-guard", DragonKit::scaleGuard);
        registry.register("tail-sweep", DragonKit::tailSweep);
        registry.register("wing-slam", DragonKit::wingSlam);
        registry.register("predators-charge", DragonKit::predatorsCharge);
        registry.register("dread-roar", DragonKit::dreadRoar);
        registry.register("meteor-fang", DragonKit::meteorFang);
        registry.register("ember-ring", DragonKit::emberRing);
        registry.register("cataclysm", DragonKit::cataclysm);
    }

    /** A slow wind-up; holding sneak extends it for more power. Passes 0 to 1 to the release. */
    private static void windUp(CastContext c, int base, int charge, DoubleConsumer release) {
        Player player = c.caster();
        int[] charged = {0};
        c.run(age -> {
            player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 4, 1));
            Fx.burst(player.getLocation().add(0, 1, 0), Particle.FLAME, 3, 0.4);
            if (age < base) {
                return true;
            }
            if (player.isSneaking() && charged[0] < charge) {
                charged[0]++;
                return true;
            }
            release.accept(charge == 0 ? 0 : (double) charged[0] / charge);
            return false;
        });
    }

    private static boolean grounded(Player player) {
        return !player.getLocation().subtract(0, 0.2, 0).getBlock().isPassable();
    }

    private static void slam(CastContext c, double radius, double hearts) {
        Player player = c.caster();
        Location at = player.getLocation();
        for (LivingEntity target : c.combat().around(player, at, radius)) {
            c.combat().damage(player, target, hearts);
            Combat.push(target, at, 0.9, 0.6);
        }
        Fx.ring(at, radius, Particle.LARGE_SMOKE);
        Fx.burst(at, Particle.EXPLOSION, 6, radius / 3);
        Fx.sound(at, "entity.generic.explode", 0.8f);
    }

    private static boolean clawRend(CastContext c) {
        Player player = c.caster();
        windUp(c, 8, 20, power -> {
            for (LivingEntity target : c.combat().cone(player, c.value("range"), 120)) {
                c.combat().damage(player, target, c.value("hearts") + c.value("bonus") * power);
            }
            Location front = player.getEyeLocation().add(player.getEyeLocation().getDirection().multiply(2));
            Fx.burst(front, Particle.SWEEP_ATTACK, 5, 0.8);
            Fx.sound(front, "entity.player.attack.sweep", 0.6f);
        });
        return true;
    }

    private static boolean dragonBreath(CastContext c) {
        Player player = c.caster();
        c.effects().every(c.id(), c.spec().id(), c.ticks("duration"), 2, age -> {
            Location eye = player.getEyeLocation();
            for (double distance = 1.5; distance <= c.value("range"); distance += 1.5) {
                Fx.burst(eye.clone().add(eye.getDirection().multiply(distance)), Particle.FLAME, 6, distance * 0.12);
            }
            if (age % 10 == 0) {
                for (LivingEntity target : c.combat().cone(player, c.value("range"), 50)) {
                    c.combat().damage(player, target, c.value("hearts"));
                }
                Fx.sound(eye, "entity.blaze.shoot", 0.7f);
            }
        });
        return true;
    }

    private static boolean scaleGuard(CastContext c) {
        c.statuses().apply(c.id(), Status.GUARD, c.value("duration"));
        c.caster().addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, c.ticks("duration"), 0));
        Fx.burst(c.caster().getLocation().add(0, 1, 0), Particle.CRIT, 40, 0.6);
        Fx.sound(c.caster().getLocation(), "item.armor.equip_netherite", 0.6f);
        return true;
    }

    private static boolean tailSweep(CastContext c) {
        Player player = c.caster();
        for (LivingEntity target : c.combat().around(player, player.getLocation(), c.value("radius"))) {
            c.combat().damage(player, target, c.value("hearts"));
            Combat.push(target, player.getLocation(), c.value("knockback"), 0.45);
        }
        Fx.ring(player.getLocation().add(0, 0.6, 0), c.value("radius"), Particle.SWEEP_ATTACK);
        Fx.sound(player.getLocation(), "entity.ender_dragon.flap", 0.8f);
        return true;
    }

    private static boolean wingSlam(CastContext c) {
        Player player = c.caster();
        Vector leap = player.getLocation().getDirection().setY(0).multiply(0.9).setY(1.0);
        player.setVelocity(leap);
        c.statuses().apply(c.id(), Status.NO_FALL, 6);
        Fx.sound(player.getLocation(), "entity.ender_dragon.flap", 1f);
        c.run(age -> {
            if (age < 8 || (!grounded(player) && age < 60)) {
                if (age == 12) {
                    player.setVelocity(player.getVelocity().setY(-1.2));
                }
                return true;
            }
            slam(c, c.value("radius"), c.value("hearts"));
            return false;
        });
        return true;
    }

    private static boolean predatorsCharge(CastContext c) {
        Player player = c.caster();
        Vector direction = player.getLocation().getDirection().setY(0);
        if (direction.lengthSquared() < 1.0e-4) {
            return false;
        }
        direction.normalize().multiply(c.value("speed"));
        LivingEntity[] carried = {null};
        int duration = c.ticks("duration");
        c.run(age -> {
            Location ahead = player.getLocation().add(direction.clone().normalize().multiply(0.8)).add(0, 0.2, 0);
            if (!ahead.getBlock().isPassable() || age >= duration) {
                return false;
            }
            player.setVelocity(direction.clone().setY(player.getVelocity().getY()));
            Fx.burst(player.getLocation(), Particle.LARGE_SMOKE, 4, 0.4);
            if (carried[0] == null) {
                List<LivingEntity> hit = c.combat().around(player, ahead, 1.6);
                if (!hit.isEmpty()) {
                    carried[0] = hit.get(0);
                    c.combat().damage(player, carried[0], c.value("hearts"));
                }
            }
            if (carried[0] != null && carried[0].isValid()) {
                carried[0].setVelocity(direction.clone().multiply(1.15).setY(0.1));
            }
            return true;
        });
        Fx.sound(player.getLocation(), "entity.ravager.roar", 1f);
        return true;
    }

    private static boolean dreadRoar(CastContext c) {
        Player player = c.caster();
        for (LivingEntity target : c.combat().around(player, player.getLocation(), c.value("radius"))) {
            target.addPotionEffect(new PotionEffect(PotionEffectType.WEAKNESS, c.ticks("duration"), 0));
            target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, c.ticks("duration"), 1));
        }
        Fx.ring(player.getLocation().add(0, 1, 0), c.value("radius"), Particle.SMOKE);
        Fx.sound(player.getLocation(), "entity.ender_dragon.growl", 0.8f);
        return true;
    }

    private static boolean meteorFang(CastContext c) {
        Player player = c.caster();
        windUp(c, 10, 0, power -> {
            Location shot = player.getEyeLocation();
            Vector step = shot.getDirection().multiply(0.8);
            Fx.sound(shot, "entity.blaze.shoot", 0.5f);
            c.effects().add(c.id(), "meteor-fang-shot", age -> {
                shot.add(step);
                Fx.burst(shot, Particle.FLAME, 10, 0.25);
                boolean hit = !shot.getBlock().isPassable()
                        || !c.combat().around(player, shot.clone().subtract(0, 1, 0), 1.3).isEmpty();
                if (!hit) {
                    return age < 50;
                }
                for (LivingEntity target : c.combat().around(player, shot, c.value("radius"))) {
                    c.combat().damage(player, target, c.value("hearts"));
                }
                Fx.burst(shot, Particle.EXPLOSION, 4, 1);
                Fx.sound(shot, "entity.generic.explode", 1f);
                return false;
            });
        });
        return true;
    }

    private static boolean emberRing(CastContext c) {
        Player player = c.caster();
        Location center = player.getLocation();
        double radius = c.value("radius");
        Set<UUID> burned = new HashSet<>();
        c.run(age -> {
            double current = Math.min(radius, 1 + age * 0.5);
            Fx.ring(center, current, Particle.FLAME);
            for (LivingEntity target : c.combat().around(player, center, current)) {
                if (burned.add(target.getUniqueId())) {
                    c.combat().damage(player, target, c.value("hearts"));
                    target.setFireTicks(60);
                }
            }
            return current < radius;
        });
        Fx.sound(center, "entity.blaze.shoot", 0.6f);
        return true;
    }

    private static boolean cataclysm(CastContext c) {
        Player player = c.caster();
        c.statuses().apply(c.id(), Status.NO_FALL, 10);
        Fx.sound(player.getLocation(), "entity.ender_dragon.growl", 0.6f);
        c.run(age -> {
            Fx.burst(player.getLocation(), Particle.FLAME, 8, 0.6);
            if (age < 12) {
                player.setVelocity(new Vector(0, 0.8, 0));
                return true;
            }
            if (age < 52) {
                // Hanging for 40 ticks stays under the server's flight kick limit.
                player.setVelocity(new Vector(0, 0.04, 0));
                Fx.ring(player.getLocation(), 1.5, Particle.LAVA);
                return true;
            }
            if (age == 52) {
                player.setVelocity(player.getLocation().getDirection().setY(0).multiply(0.6).setY(-2.2));
                return true;
            }
            if (!grounded(player) && age < 110) {
                return true;
            }
            slam(c, c.value("radius"), c.value("hearts"));
            return false;
        });
        return true;
    }
}
