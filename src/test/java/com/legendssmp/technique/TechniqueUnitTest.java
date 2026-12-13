package com.legendssmp.technique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.legendssmp.config.SpecFile;
import com.legendssmp.essence.Essence;
import com.legendssmp.technique.dragon.DragonKit;
import com.legendssmp.technique.storm.MovementMath;
import com.legendssmp.technique.storm.StormKit;
import com.legendssmp.technique.voidessence.VoidKit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;
import org.bukkit.util.Vector;
import org.junit.jupiter.api.Test;

class TechniqueUnitTest {

    private final UUID player = UUID.randomUUID();
    private final AtomicLong clock = new AtomicLong();

    @Test
    void thereAreTenTechniquesPerEssenceAndEachHasABehavior() {
        TechniqueRegistry registry = new TechniqueRegistry();
        StormKit.register(registry);
        new VoidKit().register(registry);
        DragonKit.register(registry);
        List<String> warnings = new ArrayList<>();
        var bundled = SpecFile.bundled("techniques.yml");

        // specs() throws if a definition has no behavior or a behavior has no definition.
        registry.specs(TechniqueSpec.load(new SpecFile(bundled, bundled.getKeys(false)), warnings::add));

        assertEquals(30, registry.ids().size());
        assertTrue(warnings.isEmpty(), warnings.toString());
        for (Essence essence : Essence.values()) {
            assertEquals(List.of(1, 3, 5, 8, 11, 14, 18, 22, 26, 30),
                    registry.of(essence).stream().map(TechniqueSpec::level).toList());
            Set<String> names = registry.of(essence).stream().map(TechniqueSpec::name).collect(Collectors.toSet());
            assertEquals(10, names.size());
        }
    }

    @Test
    void cooldownsExpireWithTime() {
        Cooldowns cooldowns = new Cooldowns(clock::get);
        cooldowns.start(player, "a", 8);
        clock.set(7000);
        assertEquals(1.0, cooldowns.remaining(player, "a"));
        clock.set(8000);
        assertEquals(0.0, cooldowns.remaining(player, "a"));
    }

    @Test
    void statusesExpireAndCanBeConsumedOnce() {
        Statuses statuses = new Statuses(clock::get);
        statuses.apply(player, Statuses.Status.CHARGED, 5);
        assertTrue(statuses.consume(player, Statuses.Status.CHARGED));
        assertFalse(statuses.consume(player, Statuses.Status.CHARGED));
        statuses.apply(player, Statuses.Status.CHARGED, 5);
        clock.set(5001);
        assertFalse(statuses.has(player, Statuses.Status.CHARGED));
    }

    @Test
    void effectsEndExactlyOnceWhenFinishedOrCancelled() {
        Effects effects = new Effects(failed -> {
            throw failed;
        });
        int[] ended = {0};
        Effects.Effect forever = new Effects.Effect() {
            @Override
            public boolean tick(int age) {
                return true;
            }

            @Override
            public void end() {
                ended[0]++;
            }
        };
        effects.add(player, "a", forever);
        effects.run();
        effects.cancel(player);
        effects.cancel(player);
        effects.cancelAll();
        assertEquals(1, ended[0]);
        assertEquals(0, effects.size());
    }

    @Test
    void aDashCannotAimAtTheSkyAndCannotSkipTargets() {
        assertTrue(MovementMath.dashDirection(new Vector(0.1, 0.99, 0)).getY() < 0.25);
        assertEquals(10, MovementMath.dashTicks(12, 1.2));
        double gap = MovementMath.distanceToSegment(new Vector(5, 0, 1), new Vector(0, 0, 0), new Vector(10, 0, 0));
        assertEquals(1.0, gap, 1.0e-9);
    }
}
