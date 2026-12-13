package com.legendssmp.profile;

import com.legendssmp.persistence.ProfileRepository;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Owns every loaded profile. Profiles are loaded before the player joins, saved when they leave,
 * and kept in memory afterwards so a quick rejoin can never read older data than it just had.
 */
public final class ProfileService {

    private final ProfileRepository repository;
    private final Executor mainThread;
    private final Map<UUID, PlayerProfile> online = new HashMap<>();
    private final Map<UUID, PlayerProfile> preloaded = new ConcurrentHashMap<>();
    private final Map<UUID, PlayerProfile> retired = new ConcurrentHashMap<>();
    private final List<Consumer<PlayerProfile>> readyListeners = new ArrayList<>();
    private final Map<UUID, Object> loading = new HashMap<>();

    public ProfileService(ProfileRepository repository, Executor mainThread) {
        this.repository = repository;
        this.mainThread = mainThread;
    }

    /** Runs on the main thread each time a joining player's profile becomes usable. */
    public void onReady(Consumer<PlayerProfile> listener) {
        readyListeners.add(listener);
    }

    /** Called off the main thread during login. Throws if the data cannot be read. */
    public void preload(UUID id, String name) {
        preloaded.put(id, read(id, name).join());
    }

    private CompletableFuture<PlayerProfile> read(UUID id, String name) {
        return repository.load(id)
                .thenApply(row -> row.map(PlayerProfile::restore).orElseGet(() -> new PlayerProfile(id, name)));
    }

    public void join(UUID id, String name) {
        PlayerProfile previous = retired.remove(id);
        PlayerProfile loaded = preloaded.remove(id);
        PlayerProfile ready = previous != null ? previous : loaded;
        if (ready != null) {
            activate(ready, name);
            return;
        }
        // No login event ran (for example after a plugin reload): load without blocking.
        Object ticket = new Object();
        loading.put(id, ticket);
        read(id, name).thenAcceptAsync(profile -> {
            if (loading.remove(id, ticket)) {
                activate(profile, name);
            }
        }, mainThread);
    }

    private void activate(PlayerProfile profile, String name) {
        profile.rename(name);
        online.put(profile.id(), profile);
        readyListeners.forEach(listener -> listener.accept(profile));
    }

    public void quit(UUID id) {
        loading.remove(id);
        preloaded.remove(id);
        PlayerProfile profile = online.remove(id);
        if (profile != null) {
            retired.put(id, profile);
            save(profile);
        }
    }

    /** Drops a preloaded profile when the player never finished joining. */
    public void discard(UUID id) {
        preloaded.remove(id);
    }

    public Optional<PlayerProfile> get(UUID id) {
        return Optional.ofNullable(online.get(id));
    }

    public Collection<PlayerProfile> online() {
        return List.copyOf(online.values());
    }

    public CompletableFuture<Void> save(PlayerProfile profile) {
        profile.dirty(false);
        CompletableFuture<Void> saved = repository.save(profile.toRow());
        saved.whenComplete((done, failure) -> {
            if (failure != null) {
                profile.dirty(true);
            }
        });
        return saved;
    }

    /** Saves everything changed, including players who left while the database was failing. */
    public void saveAll() {
        online.values().stream().filter(PlayerProfile::dirty).forEach(this::save);
        retired.values().stream().filter(PlayerProfile::dirty).forEach(this::save);
    }
}
