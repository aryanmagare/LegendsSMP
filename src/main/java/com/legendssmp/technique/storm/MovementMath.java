package com.legendssmp.technique.storm;

import org.bukkit.util.Vector;

/** Pure vector math for dash movement. */
public final class MovementMath {

    private static final double MAX_CLIMB = 0.2;

    private MovementMath() {
    }

    /** A unit direction that follows where the player looks but cannot launch them into the sky. */
    public static Vector dashDirection(Vector look) {
        Vector flat = new Vector(look.getX(), 0, look.getZ());
        if (flat.lengthSquared() < 1.0e-6) {
            return new Vector(0, 0, 1);
        }
        double climb = Math.max(-MAX_CLIMB, Math.min(MAX_CLIMB, look.getY()));
        return flat.normalize().setY(climb).normalize();
    }

    public static int dashTicks(double distance, double speed) {
        return Math.max(1, (int) Math.ceil(distance / Math.max(0.1, speed)));
    }

    /** Distance from a point to the path between two positions, so fast movement cannot skip past a target. */
    public static double distanceToSegment(Vector point, Vector from, Vector to) {
        Vector path = to.clone().subtract(from);
        double length = path.lengthSquared();
        double along = length == 0 ? 0 : point.clone().subtract(from).dot(path) / length;
        double clamped = Math.max(0, Math.min(1, along));
        return point.distance(from.clone().add(path.multiply(clamped)));
    }
}
