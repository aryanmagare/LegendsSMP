package com.legendssmp.profile;

import com.legendssmp.essence.Essence;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A player's gameplay state. Only the server's main thread changes it, and every change goes
 * through a method that keeps it valid.
 */
public final class PlayerProfile {

    public static final int SLOTS = 4;
    public static final int MAX_LEVEL = 1000;

    private final UUID id;
    private String name;
    private int level = 1;
    private long xp;
    private double energy = 100;
    private long coins;
    private Essence essence;
    private final String[] slots = new String[SLOTS];
    private int selectedSlot;
    private boolean dirty;

    public PlayerProfile(UUID id, String name) {
        this.id = id;
        this.name = name;
    }

    /** XP needed to go from {@code level} to the next one. */
    public static long xpForNextLevel(int level) {
        return level * 100L;
    }

    /** Rebuilds a stored profile, pulling out-of-range values back into range. */
    public static PlayerProfile restore(ProfileRow row) {
        PlayerProfile profile = new PlayerProfile(row.id(), row.name());
        profile.level = Math.max(1, Math.min(MAX_LEVEL, row.level()));
        profile.xp = Math.max(0, Math.min(xpForNextLevel(profile.level) - 1, row.xp()));
        profile.energy = Math.max(0, row.energy());
        profile.coins = Math.max(0, row.coins());
        profile.essence = Essence.parse(row.essence()).orElse(null);
        String[] stored = row.slots() == null ? new String[0] : row.slots().split(",", -1);
        for (int i = 0; i < SLOTS && i < stored.length; i++) {
            profile.slots[i] = stored[i].isEmpty() ? null : stored[i];
        }
        return profile;
    }

    /** An immutable copy, safe to hand to the database thread. */
    public ProfileRow toRow() {
        List<String> names = new ArrayList<>(SLOTS);
        for (String slot : slots) {
            names.add(slot == null ? "" : slot);
        }
        return new ProfileRow(id, name, level, xp, energy, coins,
                essence == null ? null : essence.name(), String.join(",", names));
    }

    /** @return how many levels were gained */
    public int addXp(long amount) {
        requirePositive(amount);
        int gained = 0;
        xp += Math.min(amount, 1_000_000_000L);
        while (level < MAX_LEVEL && xp >= xpForNextLevel(level)) {
            xp -= xpForNextLevel(level);
            level++;
            gained++;
        }
        if (level == MAX_LEVEL) {
            xp = Math.min(xp, xpForNextLevel(level) - 1);
        }
        dirty = true;
        return gained;
    }

    public boolean spendEnergy(double amount) {
        requirePositive(amount);
        if (energy < amount) {
            return false;
        }
        energy -= amount;
        dirty = true;
        return true;
    }

    public void restoreEnergy(double amount, double max) {
        requirePositive(amount);
        double next = Math.min(max, energy + amount);
        if (next != energy) {
            energy = next;
            dirty = true;
        }
    }

    public void deposit(long amount) {
        requirePositive(amount);
        coins = Math.addExact(coins, amount);
        dirty = true;
    }

    public boolean withdraw(long amount) {
        requirePositive(amount);
        if (coins < amount) {
            return false;
        }
        coins -= amount;
        dirty = true;
        return true;
    }

    /** Picks an essence. Refused once one is set. */
    public boolean chooseEssence(Essence choice) {
        if (essence != null || choice == null) {
            return false;
        }
        essence = choice;
        dirty = true;
        return true;
    }

    /** Admin reset back to a new player's state. Coins are kept. */
    public void resetProgress(double maxEnergy) {
        level = 1;
        xp = 0;
        energy = maxEnergy;
        essence = null;
        for (int i = 0; i < SLOTS; i++) {
            slots[i] = null;
        }
        selectedSlot = 0;
        dirty = true;
    }

    /** Puts a technique in a slot, removing it from any other slot first. */
    public void assign(int slot, String technique) {
        if (slot < 0 || slot >= SLOTS) {
            throw new IllegalArgumentException("slot " + slot);
        }
        for (int i = 0; i < SLOTS; i++) {
            if (technique != null && technique.equals(slots[i])) {
                slots[i] = null;
            }
        }
        slots[slot] = technique;
        dirty = true;
    }

    public Optional<String> slot(int slot) {
        return Optional.ofNullable(slots[slot]);
    }

    public int selectedSlot() {
        return selectedSlot;
    }

    /** Moves the selection to the next filled slot in the given direction. */
    public void cycleSlot(int direction) {
        int step = direction < 0 ? -1 : 1;
        for (int i = 1; i <= SLOTS; i++) {
            int candidate = Math.floorMod(selectedSlot + step * i, SLOTS);
            if (slots[candidate] != null) {
                selectedSlot = candidate;
                return;
            }
        }
    }

    private static void requirePositive(double amount) {
        if (!(amount >= 0) || Double.isInfinite(amount)) {
            throw new IllegalArgumentException("amount must be zero or more: " + amount);
        }
    }

    public UUID id() {
        return id;
    }

    public String name() {
        return name;
    }

    public void rename(String newName) {
        if (!newName.equals(name)) {
            name = newName;
            dirty = true;
        }
    }

    public int level() {
        return level;
    }

    public long xp() {
        return xp;
    }

    public double energy() {
        return energy;
    }

    public long coins() {
        return coins;
    }

    public Optional<Essence> essence() {
        return Optional.ofNullable(essence);
    }

    boolean dirty() {
        return dirty;
    }

    void dirty(boolean value) {
        dirty = value;
    }
}
