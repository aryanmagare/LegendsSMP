package com.legendssmp.profile;

import com.legendssmp.config.PluginConfig;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;

/** XP and coins for kills. */
public final class KillRewardListener implements Listener {

    private final Progression progression;
    private final Supplier<PluginConfig> config;
    private final Predicate<Entity> noReward;
    private final Map<String, Long> recentPlayerKills = new HashMap<>();

    public KillRewardListener(Progression progression, Supplier<PluginConfig> config, Predicate<Entity> noReward) {
        this.progression = progression;
        this.config = config;
        this.noReward = noReward;
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();
        if (killer != null && event.getEntity() instanceof Enemy && !noReward.test(event.getEntity())) {
            progression.reward(killer, config.get().mobXp(), config.get().mobCoins());
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) {
            return;
        }
        long now = System.currentTimeMillis();
        String pair = killer.getUniqueId() + ":" + victim.getUniqueId();
        Long last = recentPlayerKills.get(pair);
        if (last == null || now - last >= config.get().repeatKillMinutes() * 60_000L) {
            recentPlayerKills.put(pair, now);
            progression.reward(killer, config.get().playerKillXp(), 0);
        }
    }
}
