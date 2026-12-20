package dev.toxi.aurionGo.feature.itemtools.command;

import dev.toxi.aurionGo.feature.itemtools.ItemToolsService;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

public final class HatCommand implements CommandExecutor {

    public static final String PERMISSION = "auriongo.command.item.hat";

    private final ItemToolsService service;

    public HatCommand(ItemToolsService service) {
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
                "item-tools.hat-usage",
                Map.of("command", label.toLowerCase(Locale.ROOT))
            );
            return true;
        }

        if (!applyHat(player.getInventory())) {
            this.service.send(player, "item-tools.no-item", Map.of());
            return true;
        }

        this.service.send(player, "item-tools.hat-applied", Map.of());
        return true;
    }

    /**
     * Надевает предмет из основной руки на голову. Если на голове уже есть
     * предмет, он возвращается в основную руку.
     *
     * @return {@code false}, если в основной руке пусто
     */
    public static boolean applyHat(PlayerInventory inventory) {
        ItemStack handItem = inventory.getItemInMainHand();

        if (handItem == null || handItem.isEmpty()) {
            return false;
        }

        ItemStack previousHelmet = inventory.getHelmet();
        inventory.setHelmet(handItem.clone());
        inventory.setItemInMainHand(
            previousHelmet == null || previousHelmet.getType().isAir()
                ? new ItemStack(Material.AIR)
                : previousHelmet.clone()
        );
        return true;
    }
}
