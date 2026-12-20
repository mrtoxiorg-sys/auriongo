package dev.toxi.aurionGo.feature.size.command;

import dev.toxi.aurionGo.feature.size.SizeService;
import java.util.Locale;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class SizeCommand implements CommandExecutor {

    private final SizeService service;

    public SizeCommand(SizeService service) {
        this.service = service;
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!sender.hasPermission(SizeService.PERMISSION)) {
            sendNoPermission(sender);
            return true;
        }

        if (args.length == 1) {
            if (!(sender instanceof Player player)) {
                sendPlayerOnly(sender);
                return true;
            }

            this.service.applySize(sender, player, args[0]);
            return true;
        }

        if (args.length == 2) {
            boolean self =
                sender instanceof Player player &&
                player.getName().equalsIgnoreCase(args[0]);

            if (
                !self &&
                !sender.hasPermission(SizeService.OTHERS_PERMISSION)
            ) {
                sendNoPermission(sender);
                return true;
            }

            Player target = Bukkit.getPlayerExact(args[0]);

            if (target == null) {
                sender.sendMessage(
                    this.service.formatter().render(
                        "size.player-not-found",
                        Map.of("player", args[0])
                    )
                );
                return true;
            }

            this.service.applySize(sender, target, args[1]);
            return true;
        }

        sender.sendMessage(
            this.service.formatter().render(
                "size.usage",
                Map.of("command", label.toLowerCase(Locale.ROOT))
            )
        );
        return true;
    }

    private void sendNoPermission(CommandSender sender) {
        sender.sendMessage(
            this.service
                .formatter()
                .render("errors.no-permission", Map.of())
        );
    }

    private void sendPlayerOnly(CommandSender sender) {
        sender.sendMessage(
            this.service
                .formatter()
                .render("errors.player-only", Map.of())
        );
    }
}
