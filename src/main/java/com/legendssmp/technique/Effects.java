package com.legendssmp.technique;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * Every multi-tick behavior in the plugin, advanced by one shared task. Nothing schedules its own
 * repeating task, so cancelling an owner or shutting down reliably stops everything.
 */
public final class Effects implements Runnable {

    /** A behavior that lasts several ticks. */
    public interface Effect {
        /** @return false when finished */
        boolean tick(int age);

        /** Called exactly once, whether the effect finished or was cancelled. */
        default void end() {
        }
    }

    private static final class Running {
        private final UUID owner;
        private final String key;
        private final Effect effect;
        private int age;
        private boolean done;

        private Running(UUID owner, String key, Effect effect) {
            this.owner = owner;
            this.key = key;
            this.effect = effect;
        }
    }

    private final List<Running> running = new ArrayList<>();
    private Consumer<RuntimeException> onError;

    public Effects(Consumer<RuntimeException> onError) {
        this.onError = onError;
    }

    public void onError(Consumer<RuntimeException> handler) {
        onError = handler;
    }

    public void add(UUID owner, String key, Effect effect) {
        running.add(new Running(owner, key, effect));
    }

    /** Runs an action every {@code interval} ticks for {@code duration} ticks. */
    public void every(UUID owner, String key, int duration, int interval, IntConsumer action) {
        add(owner, key, age -> {
            if (age % interval == 0) {
                action.accept(age);
            }
            return age + 1 < duration;
        });
    }

    public void later(UUID owner, String key, int delay, Runnable action) {
        add(owner, key, age -> {
            if (age < delay) {
                return true;
            }
            action.run();
            return false;
        });
    }

    public boolean isRunning(UUID owner, String key) {
        return running.stream().anyMatch(entry -> entry.owner.equals(owner) && entry.key.equals(key));
    }

    @Override
    public void run() {
        for (Running entry : List.copyOf(running)) {
            if (entry.done) {
                continue;
            }
            boolean keep = false;
            try {
                keep = entry.effect.tick(entry.age++);
            } catch (RuntimeException failed) {
                onError.accept(failed);
            }
            if (!keep) {
                finish(entry);
            }
        }
    }

    public void cancel(UUID owner) {
        List.copyOf(running).stream().filter(entry -> entry.owner.equals(owner)).forEach(this::finish);
    }

    public void cancel(UUID owner, String key) {
        List.copyOf(running).stream().filter(entry -> entry.owner.equals(owner) && entry.key.equals(key))
                .forEach(this::finish);
    }

    public void cancelAll() {
        List.copyOf(running).forEach(this::finish);
    }

    public int size() {
        return running.size();
    }

    private void finish(Running entry) {
        if (entry.done) {
            return;
        }
        entry.done = true;
        running.remove(entry);
        try {
            entry.effect.end();
        } catch (RuntimeException failed) {
            onError.accept(failed);
        }
    }
}
