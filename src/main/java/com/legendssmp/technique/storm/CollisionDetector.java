package com.legendssmp.technique.storm;

import com.legendssmp.technique.Combat;
import java.util.List;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** Wall and target collision for a dashing player. */
public final class CollisionDetector {

    private static final double HIT_RADIUS = 1.4;

    private final Combat combat;

    public CollisionDetector(Combat combat) {
        this.combat = combat;
    }

    public boolean wallAhead(Location feet, Vector direction) {
        Location next = feet.clone().add(direction.getX() * 0.7, 0.1, direction.getZ() * 0.7);
        return !next.getBlock().isPassable() || !next.add(0, 1, 0).getBlock().isPassable();
    }

    /** Targets touched while moving from one position to another. */
    public List<LivingEntity> hits(Player dasher, Location from, Location to) {
        Vector start = from.toVector();
        Vector end = to.toVector();
        double reach = from.distance(to) / 2 + HIT_RADIUS + 1;
        Location middle = from.clone().add(to).multiply(0.5);
        return combat.around(dasher, middle, reach).stream()
                .filter(target -> MovementMath.distanceToSegment(target.getLocation().toVector(), start, end)
                        <= HIT_RADIUS)
                .toList();
    }
}
