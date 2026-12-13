package com.legendssmp.technique;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

/** Timed conditions on players and mobs. */
public final class Statuses {

    public enum Status {
        CHARGED, VOLT, GUARD, PHASED, SILENCED, ANCHORED, NO_FALL, OVERCHARGE
    }

    private final LongSupplier millis;
    private final Map<UUID, Map<Status, Long>> active = new HashMap<>();

    public Statuses(LongSupplier millis) {
        this.millis = millis;
    }

    public void apply(UUID target, Status status, double seconds) {
        active.computeIfAbsent(target, id -> new EnumMap<>(Status.class))
                .put(status, millis.getAsLong() + (long) (seconds * 1000));
    }

    public boolean has(UUID target, Status status) {
        Map<Status, Long> mine = active.get(target);
        Long end = mine == null ? null : mine.get(status);
        return end != null && end > millis.getAsLong();
    }

    /** Removes the status and reports whether it was active. */
    public boolean consume(UUID target, Status status) {
        boolean had = has(target, status);
        Map<Status, Long> mine = active.get(target);
        if (mine != null) {
            mine.remove(status);
        }
        return had;
    }

    public void clear(UUID target) {
        active.remove(target);
    }

    /** Forgets targets whose statuses have all run out, such as mobs that despawned. */
    public void prune() {
        long now = millis.getAsLong();
        active.values().forEach(statuses -> statuses.values().removeIf(end -> end <= now));
        active.values().removeIf(Map::isEmpty);
    }
}
