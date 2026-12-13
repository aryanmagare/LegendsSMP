package com.legendssmp.technique;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.legendssmp.LegendsSMP;
import com.legendssmp.essence.Essence;
import com.legendssmp.hud.SidebarStyle;
import com.legendssmp.profile.PlayerProfile;
import com.legendssmp.technique.TechniqueManager.Outcome;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.EntityType;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Casting on a simulated server. Tests the simulator cannot run are reported as skipped. */
class TechniqueServerTest {

    private ServerMock server;
    private LegendsSMP plugin;
    private PlayerMock player;
    private PlayerProfile profile;

    @BeforeEach
    void start() throws InterruptedException {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(LegendsSMP.class);
        plugin.hud().sidebars().style(new SidebarStyle() {
            @Override
            public void prepare(Objective objective) {
            }

            @Override
            public void text(Score score, Component line) {
            }
        });
        player = server.addPlayer();
        for (int i = 0; i < 200 && plugin.profiles().get(player.getUniqueId()).isEmpty(); i++) {
            Thread.sleep(10);
            server.getScheduler().performOneTick();
        }
        profile = plugin.profiles().get(player.getUniqueId()).orElseThrow();
    }

    @AfterEach
    void stop() {
        MockBukkit.unmock();
    }

    @Test
    void castingChecksEssenceLevelEnergyAndCooldown() {
        TechniqueManager techniques = plugin.techniques();
        assertEquals(Outcome.UNAVAILABLE, techniques.cast(player, "volt-strike"));
        profile.chooseEssence(Essence.STORM);
        assertEquals(Outcome.LOCKED, techniques.cast(player, "volt-strike"));
        profile.addXp(100_000);
        assertEquals(Outcome.UNAVAILABLE, techniques.cast(player, "claw-rend"));
        profile.spendEnergy(90);
        assertEquals(Outcome.NO_ENERGY, techniques.cast(player, "volt-strike"));
        profile.restoreEnergy(90, 100);
        assertEquals(Outcome.CAST, techniques.cast(player, "volt-strike"));
        assertEquals(85, profile.energy());
        assertEquals(Outcome.ON_COOLDOWN, techniques.cast(player, "volt-strike"));
        assertEquals(85, profile.energy());
    }

    @ParameterizedTest
    @CsvSource({
        "storm-dash", "arc-bolt", "volt-strike", "tempest-leap", "chain-lightning", "thunder-step",
        "static-field", "ball-lightning", "overcharge", "judgement", "void-step", "open-rift", "rift-recall",
        "void-grasp", "gravity-well", "swap", "silence", "phase-shift", "collapse", "event-horizon", "claw-rend",
        "dragon-breath", "scale-guard", "tail-sweep", "wing-slam", "predators-charge", "dread-roar",
        "meteor-fang", "ember-ring", "cataclysm"
    })
    void runsToCompletionWithoutErrors(String id) {
        TechniqueManager techniques = plugin.techniques();
        techniques.kit().effects().onError(failed -> {
            throw failed;
        });
        TechniqueSpec spec = techniques.registry().spec(id).orElseThrow();
        profile.chooseEssence(spec.essence());
        profile.addXp(100_000);
        var zombie = player.getWorld().spawnEntity(player.getLocation().add(0, 0, 3), EntityType.ZOMBIE);
        techniques.kit().statuses().apply(zombie.getUniqueId(), Statuses.Status.CHARGED, 30);

        techniques.registry().behavior(id).cast(new CastContext(player, profile, spec, techniques.kit()));
        for (int i = 0; i < 400; i++) {
            techniques.kit().effects().run();
        }

        assertEquals(0, techniques.kit().effects().size(), "effects still running");
        assertTrue(player.isOnline());
    }
}
