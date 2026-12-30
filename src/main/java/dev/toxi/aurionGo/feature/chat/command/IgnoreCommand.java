package dev.toxi.aurionGo.feature.chat.command;

import dev.toxi.aurionGo.feature.chat.ChatService;
import dev.toxi.aurionGo.feature.chat.IgnoreService;
import java.util.List;
import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class IgnoreCommand
    implements CommandExecutor, TabCompleter {

    private static final String PERMISSION =
        "auriongo.command.chat.ignore";
    private static final String AURIONGO_WILDCARD = "auriongo.*";
    private static final String GLOBAL_WILDCARD = "*";

    private final ChatService chatService;

    public IgnoreCommand(ChatService chatService) {
        this.chatService = chatService;
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!canUse(sender)) {
            this.chatService.sendChatNotice(
                sender,
                "errors.no-permission",
                Map.of(),
                Map.of()
            );
            return true;
        }

        if (!(sender instanceof Player player)) {
            this.chatService.sendChatNotice(
                sender,
                "errors.player-only",
                Map.of(),
                Map.of()
            );
            return true;
        }

        if (args.length != 1) {
            this.chatService.sendChatNotice(
                player,
                "chat.commands.ignore.usage",
                Map.of(),
                Map.of()
            );
            return true;
        }

        if (player.getName().equalsIgnoreCase(args[0])) {
            this.chatService.sendChatNotice(
                player,
                "chat.messages.ignore-self",
                Map.of(),
                Map.of()
            );
            return true;
        }

        Player target = this.chatService.findOnlinePlayer(args[0]);

        if (target == null) {
            this.chatService.sendChatNotice(
                player,
                "chat.messages.player-not-found",
                Map.of("target", args[0]),
                Map.of()
            );
            return true;
        }

        IgnoreService.ToggleResult result = this.chatService
            .ignoreService()
            .toggle(player, target);

        if (!result.success()) {
            this.chatService.sendChatNotice(
                player,
                "chat.messages.ignore-failed",
                Map.of(),
                Map.of()
            );
            return true;
        }

        this.chatService.sendChatNotice(
            player,
            result.ignored()
                ? "chat.messages.ignore-enabled"
                : "chat.messages.ignore-disabled",
            Map.of("player", target.getName()),
            Map.of()
        );
        return true;
    }

    private static boolean canUse(CommandSender sender) {
        return (
            sender.hasPermission(PERMISSION) ||
            sender.isOp() ||
            sender.hasPermission(AURIONGO_WILDCARD) ||
            sender.hasPermission(GLOBAL_WILDCARD)
        );
    }

    @Override
    public List<String> onTabComplete(
        CommandSender sender,
        Command command,
        String alias,
        String[] args
    ) {
        if (
            args.length != 1 ||
            !(sender instanceof Player player) ||
            !canUse(sender)
        ) {
            return List.of();
        }

        String partial = args[0].toLowerCase();

        return Bukkit.getOnlinePlayers()
            .stream()
            .filter(target ->
                !target.getUniqueId().equals(player.getUniqueId())
            )
            .filter(this.chatService::isReachable)
            .map(Player::getName)
            .filter(name -> name.toLowerCase().startsWith(partial))
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }
}
