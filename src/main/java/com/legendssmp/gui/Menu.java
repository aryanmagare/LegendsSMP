package com.legendssmp.gui;

import java.util.HashMap;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * A chest menu. Buttons are looked up by slot, never by reading the clicked item, and are rebuilt
 * from current game state every time the menu is drawn.
 */
public abstract class Menu implements InventoryHolder {

    private final Inventory inventory;
    private final Map<Integer, Runnable> actions = new HashMap<>();

    protected Menu(int rows, String title) {
        inventory = Bukkit.createInventory(this, rows * 9, Component.text(title));
    }

    protected abstract void render(Player viewer);

    public void open(Player viewer) {
        draw(viewer);
        viewer.openInventory(inventory);
    }

    /** Redraws from current state without reopening. */
    public void draw(Player viewer) {
        actions.clear();
        inventory.clear();
        render(viewer);
    }

    protected void icon(int slot, ItemStack item) {
        inventory.setItem(slot, item);
    }

    protected void button(int slot, ItemStack item, Runnable action) {
        inventory.setItem(slot, item);
        actions.put(slot, action);
    }

    public void click(int slot) {
        Runnable action = actions.get(slot);
        if (action != null) {
            action.run();
        }
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
