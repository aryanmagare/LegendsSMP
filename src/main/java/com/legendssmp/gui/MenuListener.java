package com.legendssmp.gui;

import java.util.function.Consumer;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;

/**
 * Cancels every click and drag while a menu is open, including shift-clicks from the player's own
 * inventory, number keys and double-clicks. Only a plain click on a menu slot does anything.
 */
public final class MenuListener implements Listener {

    private final Consumer<Runnable> nextTick;

    public MenuListener(Consumer<Runnable> nextTick) {
        this.nextTick = nextTick;
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Menu menu)) {
            return;
        }
        event.setCancelled(true);
        int slot = event.getRawSlot();
        boolean plain = event.isLeftClick() || event.isRightClick();
        if (plain && !event.isShiftClick() && slot >= 0 && slot < menu.getInventory().getSize()) {
            // Opening or closing inventories inside a click event is unsafe, so act next tick.
            nextTick.accept(() -> {
                if (event.getWhoClicked().getOpenInventory().getTopInventory().getHolder() == menu) {
                    menu.click(slot);
                }
            });
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu) {
            event.setCancelled(true);
        }
    }

    public static void closeAll() {
        Bukkit.getOnlinePlayers().stream()
                .filter(player -> {
                    var top = player.getOpenInventory().getTopInventory();
                    return top != null && top.getHolder() instanceof Menu;
                })
                .forEach(player -> player.closeInventory());
    }
}
