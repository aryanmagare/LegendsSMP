package com.legendssmp.technique;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

/** Cooldowns by player. Deliberately kept across a relog so leaving cannot reset them. */
public final class Cooldowns {

    private final LongSupplier millis;
    private final Map<UUID, Map<String, Long>> ends = new HashMap<>();

    public Cooldowns(LongSupplier millis) {
        this.millis = millis;
    }

    public void start(UUID player, String key, double seconds) {
        ends.computeIfAbsent(player, id -> new HashMap<>()).put(key, millis.getAsLong() + (long) (seconds * 1000));
    }

    /** Seconds left, or 0 when ready. */
    public double remaining(UUID player, String key) {
        Long end = ends.getOrDefault(player, Map.of()).get(key);
        return end == null ? 0 : Math.max(0, end - millis.getAsLong()) / 1000.0;
    }

    public void clear(UUID player) {
        ends.remove(player);
    }
}
