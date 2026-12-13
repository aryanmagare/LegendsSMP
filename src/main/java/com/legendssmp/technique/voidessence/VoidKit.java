package com.legendssmp.technique.voidessence;

import com.legendssmp.technique.CastContext;
import com.legendssmp.technique.Fx;
import com.legendssmp.technique.Statuses.Status;
import com.legendssmp.technique.TechniqueRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.block.Block;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

/**
 * The Void techniques: set up rifts, control where enemies stand, then strike. The package cannot
 * be called "void" because that is a Java keyword.
 */
public final class VoidKit {

    private record Rift(String key, Location at) {
    }

    private final Map<UUID, List<Rift>> rifts = new HashMap<>();
    private int nextRift;

    public void register(TechniqueRegistry registry) {
        registry.register("void-step", this::voidStep);
        registry.register("open-rift", this::openRift);
        registry.register("rift-recall", this::riftRecall);
        registry.register("void-grasp", this::voidGrasp);
        registry.register("gravity-well", this::gravityWell);
        registry.register("swap", this::swap);
        registry.register("silence", this::silence);
        registry.register("phase-shift", this::phaseShift);
        registry.register("collapse", this::collapse);
        registry.register("event-horizon", this::eventHorizon);
    }

    public int riftCount(UUID owner) {
        return rifts.getOrDefault(owner, List.of()).size();
    }

    private static boolean standable(Location feet) {
        return feet.getBlock().isPassable() && feet.clone().add(0, 1, 0).getBlock().isPassable();
    }

    private boolean voidStep(CastContext c) {
        Player player = c.caster();
        Location start = player.getLocation();
        Vector direction = start.getDirection();
        Location best = null;
        for (double distance = 0.5; distance <= c.value("range"); distance += 0.5) {
            Location step = start.clone().add(direction.clone().multiply(distance));
            if (!standable(step)) {
                break;
            }
            best = step;
        }
        if (best == null || best.distanceSquared(start) < 1) {
            return false;
        }
        Fx.burst(start.clone().add(0, 1, 0), Particle.PORTAL, 30, 0.3);
        player.teleport(best);
        Fx.burst(best.clone().add(0, 1, 0), Particle.REVERSE_PORTAL, 30, 0.3);
        Fx.sound(best, "entity.enderman.teleport", 1.2f);
        return true;
    }

    private boolean openRift(CastContext c) {
        Player player = c.caster();
        Block block = player.getTargetBlockExact((int) c.value("range"));
        Location at = block != null ? block.getLocation().add(0.5, 1, 0.5)
                : player.getEyeLocation().add(player.getEyeLocation().getDirection().multiply(c.value("range")));
        UUID owner = c.id();
        List<Rift> mine = rifts.computeIfAbsent(owner, id -> new ArrayList<>());
        if (mine.size() >= (int) c.value("max")) {
            c.effects().cancel(owner, mine.get(0).key());
            mine = rifts.computeIfAbsent(owner, id -> new ArrayList<>());
        }
        Rift rift = new Rift("rift-" + nextRift++, at);
        mine.add(rift);
        int duration = c.ticks("duration");
        // The rift is itself an effect, so death, quitting and shutdown remove it.
        c.effects().add(owner, rift.key(), new com.legendssmp.technique.Effects.Effect() {
            @Override
            public boolean tick(int age) {
                if (age % 5 == 0) {
                    Fx.burst(rift.at(), Particle.REVERSE_PORTAL, 12, 0.3);
                }
                return age < duration;
            }

            @Override
            public void end() {
                List<Rift> current = rifts.get(owner);
                if (current != null) {
                    current.remove(rift);
                    if (current.isEmpty()) {
                        rifts.remove(owner);
                    }
                }
            }
        });
        Fx.sound(at, "block.portal.trigger", 1.6f);
        return true;
    }

    /** The owner's rift closest to the crosshair, within range in the same world. */
    private Optional<Rift> aimedRift(Player player, double range, double maxDegrees) {
        Vector eye = player.getEyeLocation().toVector();
        Vector look = player.getEyeLocation().getDirection();
        return rifts.getOrDefault(player.getUniqueId(), List.of()).stream()
                .filter(rift -> rift.at().getWorld().equals(player.getWorld())
                        && rift.at().distance(player.getLocation()) <= range)
                .filter(rift -> look.angle(rift.at().toVector().subtract(eye)) <= Math.toRadians(maxDegrees))
                .min(Comparator.comparingDouble(rift -> look.angle(rift.at().toVector().subtract(eye))));
    }

    private boolean riftRecall(CastContext c) {
        Player player = c.caster();
        Optional<Rift> rift = aimedRift(player, c.value("range"), 25).filter(found -> standable(found.at()));
        if (rift.isEmpty()) {
            return false;
        }
        Location destination = rift.get().at().clone();
        destination.setDirection(player.getLocation().getDirection());
        player.teleport(destination);
        c.effects().cancel(c.id(), rift.get().key());
        Fx.sound(destination, "entity.enderman.teleport", 0.8f);
        return true;
    }

    private boolean voidGrasp(CastContext c) {
        Player player = c.caster();
        LivingEntity target = c.combat().aimed(player, c.value("range"));
        if (target == null) {
            return false;
        }
        Fx.line(player.getEyeLocation(), target.getLocation().add(0, 1, 0), Particle.PORTAL);
        c.combat().damage(player, target, c.value("hearts"));
        Vector pull = player.getLocation().toVector().subtract(target.getLocation().toVector());
        target.setVelocity(pull.multiply(0.18).setY(0.35));
        Fx.sound(target.getLocation(), "entity.enderman.teleport", 0.6f);
        return true;
    }

    private boolean gravityWell(CastContext c) {
        Player player = c.caster();
        Optional<Rift> rift = aimedRift(player, 30, 180);
        if (rift.isEmpty()) {
            return false;
        }
        Location center = rift.get().at().clone();
        c.effects().every(c.id(), c.spec().id(), c.ticks("duration"), 2, age -> {
            Fx.ring(center, c.value("radius") * (1 - (age % 20) / 20.0), Particle.PORTAL);
            for (LivingEntity target : c.combat().around(player, center, c.value("radius"))) {
                Vector pull = center.toVector().subtract(target.getLocation().toVector());
                if (pull.lengthSquared() > 0.5) {
                    target.setVelocity(pull.normalize().multiply(0.3));
                }
            }
        });
        Fx.sound(center, "block.portal.trigger", 0.8f);
        return true;
    }

    private boolean swap(CastContext c) {
        Player player = c.caster();
        LivingEntity target = c.combat().aimed(player, c.value("range"));
        if (target == null) {
            return false;
        }
        Fx.sound(target.getLocation(), "block.portal.trigger", 2f);
        c.run(age -> {
            if (age < 10) {
                Fx.burst(target.getLocation().add(0, 1, 0), Particle.PORTAL, 8, 0.4);
                return true;
            }
            if (target.isValid() && c.combat().canAffect(player, target)) {
                Location mine = player.getLocation();
                Location theirs = target.getLocation();
                player.teleport(theirs);
                target.teleport(mine);
                Fx.sound(mine, "entity.enderman.teleport", 1f);
                Fx.sound(theirs, "entity.enderman.teleport", 1f);
            }
            return false;
        });
        return true;
    }

    private boolean silence(CastContext c) {
        LivingEntity target = c.combat().aimed(c.caster(), c.value("range"));
        if (target == null) {
            return false;
        }
        c.statuses().apply(target.getUniqueId(), Status.SILENCED, c.value("duration"));
        target.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, c.ticks("duration"), 0));
        Fx.burst(target.getLocation().add(0, 2, 0), Particle.SMOKE, 25, 0.3);
        Fx.sound(target.getLocation(), "entity.warden.sonic_boom", 2f);
        return true;
    }

    private boolean phaseShift(CastContext c) {
        c.statuses().apply(c.id(), Status.PHASED, c.value("duration"));
        c.caster().addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, c.ticks("duration"), 0));
        Fx.burst(c.caster().getLocation().add(0, 1, 0), Particle.REVERSE_PORTAL, 40, 0.4);
        Fx.sound(c.caster().getLocation(), "entity.enderman.teleport", 1.8f);
        return true;
    }

    private boolean collapse(CastContext c) {
        Player player = c.caster();
        List<Rift> mine = List.copyOf(rifts.getOrDefault(c.id(), List.of())).stream()
                .filter(rift -> rift.at().getWorld().equals(player.getWorld()))
                .toList();
        if (mine.isEmpty()) {
            return false;
        }
        for (Rift rift : mine) {
            for (LivingEntity target : c.combat().around(player, rift.at(), c.value("radius"))) {
                c.combat().damage(player, target, c.value("hearts"));
                target.addPotionEffect(new PotionEffect(PotionEffectType.DARKNESS, 60, 0));
            }
            Fx.burst(rift.at(), Particle.SQUID_INK, 60, 1.2);
            Fx.sound(rift.at(), "entity.generic.explode", 0.7f);
            c.effects().cancel(c.id(), rift.key());
        }
        return true;
    }

    private boolean eventHorizon(CastContext c) {
        Player player = c.caster();
        Location center = player.getLocation();
        double radius = c.value("radius");
        c.effects().every(c.id(), c.spec().id(), c.ticks("duration"), 5, age -> {
            Fx.ring(center, radius, Particle.PORTAL);
            Fx.ring(center.clone().add(0, 2, 0), radius * 0.8, Particle.REVERSE_PORTAL);
            for (LivingEntity target : c.combat().around(player, center, radius)) {
                target.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 15, 2));
                c.statuses().apply(target.getUniqueId(), Status.ANCHORED, 0.5);
                Vector pull = center.toVector().subtract(target.getLocation().toVector());
                if (pull.lengthSquared() > 4) {
                    target.setVelocity(pull.normalize().multiply(0.2));
                }
            }
        });
        Fx.sound(center, "entity.warden.sonic_boom", 0.6f);
        return true;
    }
}
