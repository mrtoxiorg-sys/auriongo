package dev.toxi.aurionGo.feature.itemrename.command;

import dev.toxi.aurionGo.feature.itemrename.ItemRenameService;
import java.util.Locale;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class RenameLoreCommand implements CommandExecutor {

    public static final String PERMISSION =
        "auriongo.command.item.renamelore";

    private final ItemRenameService service;

    public RenameLoreCommand(ItemRenameService service) {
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

        if (args.length < 2) {
            this.service.send(
                player,
                "item-rename.renamelore-usage",
                Map.of("command", label.toLowerCase(Locale.ROOT))
            );
            return true;
        }

        int lineNumber;

        try {
            lineNumber = Integer.parseInt(args[0]);
        } catch (NumberFormatException exception) {
            this.service.sendInvalidLine(player);
            return true;
        }

        if (
            lineNumber < 1 ||
            lineNumber > ItemRenameService.MAX_LORE_LINES
        ) {
            this.service.sendInvalidLine(player);
            return true;
        }

        String input = ItemRenameService.joinArguments(args, 1).trim();

        if (input.isEmpty()) {
            this.service.send(
                player,
                "item-rename.renamelore-usage",
                Map.of("command", label.toLowerCase(Locale.ROOT))
            );
            return true;
        }

        this.service.renameLore(player, lineNumber, input);
        return true;
    }
}
