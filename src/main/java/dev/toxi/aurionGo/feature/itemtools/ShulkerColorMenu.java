package dev.toxi.aurionGo.feature.itemtools;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

public final class ShulkerColorMenu implements InventoryHolder {

    private static final int SIZE = 27;
    private static final int[] COLOR_SLOTS = {
        1,
        2,
        3,
        4,
        5,
        6,
        7,
        8,
        10,
        11,
        12,
        13,
        14,
        15,
        16,
        17
    };

    private final Player player;
    private final EquipmentSlot slot;
    private final ItemToolsService service;
    private Inventory inventory;

    public ShulkerColorMenu(
        Player player,
        EquipmentSlot slot,
        ItemToolsService service
    ) {
        this.player = player;
        this.slot = slot;
        this.service = service;
    }

    public void open() {
        Component title = this.service.render(
            "item-tools.shulker.title",
            Map.of()
        );
        this.inventory = Bukkit.createInventory(this, SIZE, title);
        render();
        this.player.openInventory(this.inventory);
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    public void handleClick(int clickedSlot) {
        if (
            !this.player.hasPermission(
                "auriongo.command.item.shulkercolor"
            )
        ) {
            this.player.closeInventory();
            return;
        }

        int colorIndex = colorIndexForSlot(clickedSlot);

        if (colorIndex < 0) {
            return;
        }

        ItemStack held = getHeldItem();

        if (!ShulkerColors.isShulkerBox(held)) {
            this.player.closeInventory();
            this.service.send(
                this.player,
                "item-tools.no-shulker",
                Map.of()
            );
            return;
        }

        DyeColor color = ShulkerColors.COLORS.get(colorIndex);
        ItemStack recolored = ShulkerColors.recolor(held, color);

        if (!ShulkerColors.isShulkerBox(recolored)) {
            this.service.send(
                this.player,
                "item-tools.cannot-change",
                Map.of()
            );
            return;
        }

        setHeldItem(recolored);
        this.player.closeInventory();
        this.service.send(
            this.player,
            "item-tools.color-changed",
            Map.of("color", this.service.shulkerColorName(color))
        );
    }

    private void render() {
        if (this.inventory == null) {
            return;
        }

        ItemStack filler = createItem(
            Material.GRAY_STAINED_GLASS_PANE,
            Component.space(),
            List.of()
        );

        for (int slotIndex = 0; slotIndex < SIZE; slotIndex++) {
            this.inventory.setItem(slotIndex, filler);
        }

        ItemStack held = getHeldItem();
        DyeColor current = held == null
            ? null
            : ShulkerColors.colorOf(held.getType());

        for (int index = 0; index < COLOR_SLOTS.length; index++) {
            DyeColor color = ShulkerColors.COLORS.get(index);
            this.inventory.setItem(
                COLOR_SLOTS[index],
                createColorItem(color, color == current)
            );
        }
    }

    private ItemStack createColorItem(DyeColor color, boolean selected) {
        Component displayName = text(
            "item-tools.shulker.color-name",
            Map.of(
                "hex",
                ShulkerColors.hex(color),
                "color",
                this.service.shulkerColorName(color)
            )
        );
        List<Component> lore = new ArrayList<>();
        lore.add(text("item-tools.shulker.color-lore", Map.of()));

        if (selected) {
            lore.add(text("item-tools.shulker.selected", Map.of()));
        }

        return createItem(
            ShulkerColors.materialFor(color),
            displayName,
            lore
        );
    }

    private ItemStack createItem(
        Material material,
        Component displayName,
        List<Component> lore
    ) {
        ItemStack item = ItemStack.of(material);
        item.editMeta(meta -> {
            meta.itemName(displayName);
            meta.lore(lore);
        });
        return item;
    }

    private Component text(String path, Map<String, String> placeholders) {
        return this.service
            .render(path, placeholders)
            .decorationIfAbsent(
                TextDecoration.ITALIC,
                TextDecoration.State.FALSE
            );
    }

    private int colorIndexForSlot(int slot) {
        for (int index = 0; index < COLOR_SLOTS.length; index++) {
            if (COLOR_SLOTS[index] == slot) {
                return index;
            }
        }

        return -1;
    }

    private ItemStack getHeldItem() {
        return this.slot == EquipmentSlot.OFF_HAND
            ? this.player.getInventory().getItemInOffHand()
            : this.player.getInventory().getItemInMainHand();
    }

    private void setHeldItem(ItemStack item) {
        if (this.slot == EquipmentSlot.OFF_HAND) {
            this.player.getInventory().setItemInOffHand(item);
        } else {
            this.player.getInventory().setItemInMainHand(item);
        }
    }
}
