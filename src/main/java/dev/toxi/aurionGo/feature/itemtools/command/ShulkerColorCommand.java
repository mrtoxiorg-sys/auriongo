package dev.toxi.aurionGo.feature.itemtools.command;

import dev.toxi.aurionGo.feature.itemtools.ItemToolsService;
import dev.toxi.aurionGo.feature.itemtools.ShulkerColorMenu;
import dev.toxi.aurionGo.feature.itemtools.ShulkerColors;
import java.util.Locale;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.PlayerInventory;

public final class ShulkerColorCommand implements CommandExecutor {

    public static final String PERMISSION =
        "auriongo.command.item.shulkercolor";

    private final ItemToolsService service;

    public ShulkerColorCommand(ItemToolsService service) {
        this.service = service;
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!sender.hasPermission(PERMISSION)) {
            this.service.send(sender, "errors.no-permission", Map.of());
            return true;
        }

        if (!(sender instanceof Player player)) {
            this.service.send(sender, "errors.player-only", Map.of());
            return true;
        }

        if (args.length != 0) {
            this.service.send(
                player,
                "item-tools.shulkercolor-usage",
                Map.of("command", label.toLowerCase(Locale.ROOT))
            );
            return true;
        }

        EquipmentSlot slot = findShulkerSlot(player.getInventory());

        if (slot == null) {
            this.service.send(player, "item-tools.no-shulker", Map.of());
            return true;
        }

        new ShulkerColorMenu(player, slot, this.service).open();
        return true;
    }

    private EquipmentSlot findShulkerSlot(PlayerInventory inventory) {
        if (ShulkerColors.isShulkerBox(inventory.getItemInMainHand())) {
            return EquipmentSlot.HAND;
        }

        if (ShulkerColors.isShulkerBox(inventory.getItemInOffHand())) {
            return EquipmentSlot.OFF_HAND;
        }

        return null;
    }
}
