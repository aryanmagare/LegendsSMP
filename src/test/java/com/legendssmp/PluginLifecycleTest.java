package com.legendssmp;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.legendssmp.essence.Essence;
import com.legendssmp.gui.Menu;
import com.legendssmp.hud.SidebarStyle;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Runs the plugin on a simulated server. This does not replace a run on a real Paper server. */
class PluginLifecycleTest {

    private ServerMock server;
    private LegendsSMP plugin;
    private final List<String> drawn = new ArrayList<>();

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(LegendsSMP.class);
        plugin.hud().sidebars().style(new SidebarStyle() {
            @Override
            public void prepare(Objective objective) {
            }

            @Override
            public void text(Score score, Component line) {
                drawn.add(PlainTextComponentSerializer.plainText().serialize(line));
            }
        });
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    private PlayerMock join() throws InterruptedException {
        PlayerMock player = server.addPlayer();
        awaitProfile(player);
        return player;
    }

    private void awaitProfile(PlayerMock player) throws InterruptedException {
        for (int i = 0; i < 200 && plugin.profiles().get(player.getUniqueId()).isEmpty(); i++) {
            Thread.sleep(10);
            server.getScheduler().performOneTick();
        }
        assertTrue(plugin.profiles().get(player.getUniqueId()).isPresent(), "profile did not load");
    }

    private InventoryClickEvent click(PlayerMock player, int slot, ClickType type) {
        InventoryClickEvent event = new InventoryClickEvent(player.getOpenInventory(),
                InventoryType.SlotType.CONTAINER, slot, type, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        server.getScheduler().performOneTick();
        return event;
    }

    @Test
    void enablesThenDisables() {
        assertTrue(plugin.isEnabled());
        server.getPluginManager().disablePlugin(plugin);
        assertFalse(plugin.isEnabled());
    }

    @Test
    void essenceIsChosenThroughTheMenu() throws InterruptedException {
        PlayerMock player = join();
        player.performCommand("essence");
        assertTrue(player.getOpenInventory().getTopInventory().getHolder() instanceof Menu);

        assertTrue(click(player, 11, ClickType.LEFT).isCancelled());
        assertTrue(click(player, 11, ClickType.LEFT).isCancelled());

        assertEquals(Essence.STORM, plugin.profiles().get(player.getUniqueId()).orElseThrow().essence().orElseThrow());
    }

    @Test
    void shiftClicksAreCancelledAndDoNothing() throws InterruptedException {
        PlayerMock player = join();
        player.performCommand("essence");

        assertTrue(click(player, 11, ClickType.SHIFT_LEFT).isCancelled());
        assertTrue(plugin.profiles().get(player.getUniqueId()).orElseThrow().essence().isEmpty());
    }

    @Test
    void sidebarComesBackWithFreshBoardAfterRejoin() throws InterruptedException {
        PlayerMock player = join();
        server.getScheduler().performTicks(20);
        var first = player.getScoreboard();
        assertNotSame(server.getScoreboardManager().getMainScoreboard(), first);

        player.disconnect();
        server.getScheduler().performTicks(2);
        player.reconnect();
        awaitProfile(player);
        server.getScheduler().performTicks(20);

        assertNotSame(server.getScoreboardManager().getMainScoreboard(), player.getScoreboard());
        assertNotSame(first, player.getScoreboard());
    }

    @Test
    void sidebarFollowsXpChanges() throws InterruptedException {
        PlayerMock player = join();
        server.getScheduler().performTicks(20);
        assertTrue(drawn.contains("XP: 0/100"));

        plugin.profiles().get(player.getUniqueId()).orElseThrow().addXp(30);
        server.getScheduler().performTicks(20);

        assertTrue(drawn.contains("XP: 30/100"));
    }

    @Test
    void adminCommandsNeedPermission() throws InterruptedException {
        PlayerMock player = join();
        player.performCommand("legendssmp give coins " + player.getName() + " 100");
        assertEquals(0, plugin.profiles().get(player.getUniqueId()).orElseThrow().coins());

        player.setOp(true);
        player.performCommand("legendssmp give coins " + player.getName() + " 100");
        assertEquals(100, plugin.profiles().get(player.getUniqueId()).orElseThrow().coins());
    }
}
