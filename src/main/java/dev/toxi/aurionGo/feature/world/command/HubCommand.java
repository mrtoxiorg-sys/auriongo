package dev.toxi.aurionGo.feature.world.command;

import dev.toxi.aurionGo.feature.world.WorldService;
import java.util.Locale;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class HubCommand implements CommandExecutor {

    private static final String PERMISSION = "auriongo.command.misc.hub";

    private final WorldService service;

    public HubCommand(WorldService service) {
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
            sender.sendMessage(
                this.service
                    .formatter()
                    .render("errors.no-permission", Map.of())
            );
            return true;
        }

        if (!(sender instanceof Player player)) {
            sender.sendMessage(
                this.service
                    .formatter()
                    .render("errors.player-only", Map.of())
            );
            return true;
        }

        if (args.length != 0) {
            player.sendMessage(
                this.service
                    .formatter()
                    .render(
                        "world.hub-usage",
                        Map.of("command", label.toLowerCase(Locale.ROOT))
                    )
            );
            return true;
        }

        this.service.requestLobby(player);
        return true;
    }
}
