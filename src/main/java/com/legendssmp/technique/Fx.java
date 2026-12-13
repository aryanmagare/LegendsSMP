package com.legendssmp.technique;

import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.util.Vector;

/** Particle shapes and sounds. */
public final class Fx {

    private Fx() {
    }

    public static void burst(Location at, Particle particle, int count, double spread) {
        at.getWorld().spawnParticle(particle, at, count, spread, spread, spread, 0.02);
    }

    public static void line(Location from, Location to, Particle particle) {
        Vector step = to.toVector().subtract(from.toVector());
        int points = (int) Math.min(80, Math.ceil(step.length() * 3));
        if (points == 0) {
            return;
        }
        step.multiply(1.0 / points);
        Location point = from.clone();
        for (int i = 0; i < points; i++) {
            point.add(step);
            from.getWorld().spawnParticle(particle, point, 1, 0, 0, 0, 0);
        }
    }

    public static void ring(Location center, double radius, Particle particle) {
        int points = (int) Math.min(64, Math.max(12, radius * 8));
        for (int i = 0; i < points; i++) {
            double angle = 2 * Math.PI * i / points;
            Location point = center.clone().add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius);
            center.getWorld().spawnParticle(particle, point, 1, 0, 0, 0, 0);
        }
    }

    public static void sound(Location at, String key, float pitch) {
        at.getWorld().playSound(at, key, 1f, pitch);
    }
}
