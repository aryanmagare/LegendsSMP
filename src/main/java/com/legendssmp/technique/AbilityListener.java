package com.legendssmp.technique;

import com.legendssmp.profile.ProfileService;
import com.legendssmp.technique.Statuses.Status;
import java.util.function.Consumer;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/**
 * Casting controls, status effects on damage, and cleanup. Controls: the swap-hands key casts,
 * sneak with the scroll wheel picks the slot, and sneak with swap-hands still swaps hands.
 */
public final class AbilityListener implements Listener {

    private final TechniqueManager techniques;
    private final ProfileService profiles;
    private final Consumer<Player> hudRefresh;

    public AbilityListener(TechniqueManager techniques, ProfileService profiles, Consumer<Player> hudRefresh) {
        this.techniques = techniques;
        this.profiles = profiles;
        this.hudRefresh = hudRefresh;
    }

    private boolean hasEssence(Player player) {
        return profiles.get(player.getUniqueId()).map(profile -> profile.essence().isPresent()).orElse(false);
    }

    @EventHandler(ignoreCancelled = true)
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        Player player = event.getPlayer();
        if (player.isSneaking() || !hasEssence(player) || !techniques.abilitiesAllowed(player)) {
            return;
        }
        event.setCancelled(true);
        techniques.castSelected(player);
        hudRefresh.accept(player);
    }

    @EventHandler(ignoreCancelled = true)
    public void onScroll(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        if (!player.isSneaking() || !hasEssence(player) || !techniques.abilitiesAllowed(player)) {
            return;
        }
        int difference = event.getNewSlot() - event.getPreviousSlot();
        // Scrolling across the end of the hotbar jumps by 8 the other way.
        int direction = Math.abs(difference) == 8 ? -Integer.signum(difference) : Integer.signum(difference);
        event.setCancelled(true);
        profiles.get(player.getUniqueId()).ifPresent(profile -> profile.cycleSlot(direction));
        hudRefresh.accept(player);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        Statuses statuses = techniques.kit().statuses();
        if (statuses.has(event.getEntity().getUniqueId(), Status.PHASED)
                || (event.getCause() == EntityDamageEvent.DamageCause.FALL
                        && statuses.consume(event.getEntity().getUniqueId(), Status.NO_FALL))) {
            event.setCancelled(true);
        } else if (statuses.has(event.getEntity().getUniqueId(), Status.GUARD)) {
            event.setDamage(event.getDamage() * 0.6);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onAttack(EntityDamageByEntityEvent event) {
        Statuses statuses = techniques.kit().statuses();
        if (statuses.has(event.getDamager().getUniqueId(), Status.PHASED)) {
            event.setCancelled(true);
            return;
        }
        if (event.getDamager() instanceof Player player && event.getEntity() instanceof LivingEntity victim
                && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK
                && !techniques.kit().combat().dealing()
                && techniques.kit().combat().canAffect(player, victim)
                && statuses.consume(player.getUniqueId(), Status.VOLT)) {
            double extra = techniques.registry().spec("volt-strike").map(spec -> spec.value("hearts")).orElse(0.0);
            event.setDamage(event.getDamage() + extra * 2);
            statuses.apply(victim.getUniqueId(), Status.CHARGED, 5);
            Fx.sound(victim.getLocation(), "entity.lightning_bolt.impact", 1.8f);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPearl(PlayerTeleportEvent event) {
        if (event.getCause() == PlayerTeleportEvent.TeleportCause.ENDER_PEARL
                && techniques.kit().statuses().has(event.getPlayer().getUniqueId(), Status.ANCHORED)) {
            event.setCancelled(true);
        }
    }

    private void stop(Player player) {
        techniques.kit().effects().cancel(player.getUniqueId());
        techniques.kit().statuses().clear(player.getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        stop(event.getPlayer());
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        stop(event.getEntity());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        stop(event.getPlayer());
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            techniques.kit().statuses().clear(event.getEntity().getUniqueId());
        }
    }
}
