package dev.toxi.aurionGo.feature.itemtools;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

public final class ShulkerColorListener implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (
            !(event.getView().getTopInventory().getHolder() instanceof ShulkerColorMenu menu)
        ) {
            return;
        }

        event.setCancelled(true);

        Inventory clicked = event.getClickedInventory();

        if (
            clicked == null ||
            !(clicked.getHolder() instanceof ShulkerColorMenu)
        ) {
            return;
        }

        menu.handleClick(event.getRawSlot());
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (
            event.getView().getTopInventory().getHolder() instanceof ShulkerColorMenu
        ) {
            event.setCancelled(true);
        }
    }
}
