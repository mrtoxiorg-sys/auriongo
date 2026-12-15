package dev.toxi.aurionGo.feature.itemrename.command;

import dev.toxi.aurionGo.feature.itemrename.ItemRenameService;
import java.util.Locale;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class RenameItemCommand implements CommandExecutor {

    public static final String PERMISSION =
        "auriongo.command.item.renameitem";

    private final ItemRenameService service;

    public RenameItemCommand(ItemRenameService service) {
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
            this.service.send(
                sender,
                "errors.no-permission",
                Map.of()
            );
            return true;
        }

        if (!(sender instanceof Player player)) {
            this.service.send(
                sender,
                "errors.player-only",
                Map.of()
            );
            return true;
        }

        String input = ItemRenameService.joinArguments(args, 0).trim();

        if (input.isEmpty()) {
            this.service.send(
                player,
                "item-rename.renameitem-usage",
                Map.of("command", label.toLowerCase(Locale.ROOT))
            );
            return true;
        }

        this.service.renameItem(player, input);
        return true;
    }
}
