package com.legendssmp.technique;

import java.util.List;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Tameable;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * Target selection and damage for every ability. Damage goes through the normal Bukkit call, so
 * armor applies and protection plugins can cancel it.
 */
public final class Combat {

    private BiPredicate<UUID, UUID> allies = (a, b) -> false;
    private Function<Entity, UUID> summonOwner = entity -> null;
    private Predicate<Entity> attackableProp = entity -> false;
    private boolean dealing;

    public void allies(BiPredicate<UUID, UUID> source) {
        allies = source;
    }

    public void summonOwner(Function<Entity, UUID> source) {
        summonOwner = source;
    }

    public void attackableProps(Predicate<Entity> source) {
        attackableProp = source;
    }

    public boolean areAllies(UUID first, UUID second) {
        return first.equals(second) || allies.test(first, second);
    }

    /** True while an ability is applying damage, so hit triggers do not react to it. */
    public boolean dealing() {
        return dealing;
    }

    public boolean canAffect(Player caster, Entity target) {
        if (!(target instanceof LivingEntity living) || target.equals(caster) || living.isDead()
                || living.isInvulnerable() || !target.getWorld().equals(caster.getWorld())) {
            return false;
        }
        UUID owner = summonOwner.apply(target);
        if (owner != null) {
            return !areAllies(caster.getUniqueId(), owner);
        }
        if (target instanceof ArmorStand) {
            return attackableProp.test(target);
        }
        if (target instanceof Player player) {
            return target.getWorld().getPVP() && !areAllies(caster.getUniqueId(), player.getUniqueId())
                    && (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE);
        }
        if (target instanceof Tameable pet && pet.getOwner() != null) {
            return !areAllies(caster.getUniqueId(), pet.getOwner().getUniqueId());
        }
        return true;
    }

    public void damage(Player caster, LivingEntity target, double hearts) {
        if (!canAffect(caster, target)) {
            return;
        }
        boolean previous = dealing;
        dealing = true;
        try {
            target.damage(hearts * 2, caster);
        } finally {
            dealing = previous;
        }
    }

    public List<LivingEntity> around(Player caster, Location center, double radius) {
        return center.getWorld().getNearbyLivingEntities(center, radius).stream()
                .filter(entity -> entity.getLocation().distanceSquared(center) <= radius * radius + 1)
                .filter(entity -> canAffect(caster, entity))
                .toList();
    }

    /** Targets in front of the caster within an arc of {@code degrees}. */
    public List<LivingEntity> cone(Player caster, double range, double degrees) {
        Vector facing = caster.getEyeLocation().getDirection();
        double limit = Math.toRadians(degrees / 2);
        return around(caster, caster.getLocation(), range).stream()
                .filter(entity -> {
                    Vector toward = entity.getLocation().toVector().subtract(caster.getLocation().toVector());
                    return toward.lengthSquared() < 1 || toward.angle(facing) <= limit;
                })
                .toList();
    }

    /** The target under the caster's crosshair, not through walls, or null. */
    public LivingEntity aimed(Player caster, double range) {
        Location eye = caster.getEyeLocation();
        RayTraceResult hit = caster.getWorld().rayTrace(eye, eye.getDirection(), range, FluidCollisionMode.NEVER,
                true, 0.6, entity -> canAffect(caster, entity));
        return hit != null && hit.getHitEntity() instanceof LivingEntity living ? living : null;
    }

    public static void push(LivingEntity target, Location from, double strength, double lift) {
        Vector away = target.getLocation().toVector().subtract(from.toVector()).setY(0);
        if (away.lengthSquared() < 1.0e-4) {
            away = new Vector(1, 0, 0);
        }
        target.setVelocity(away.normalize().multiply(strength).setY(lift));
    }
}
