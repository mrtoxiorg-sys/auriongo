package dev.toxi.aurionGo.feature.chat.command;

import dev.toxi.aurionGo.feature.chat.ChatService;
import dev.toxi.aurionGo.feature.chat.ChatSettingsMenu;
import dev.toxi.aurionGo.feature.chat.ChatSettingsService;
import dev.toxi.aurionGo.message.MessageFormatter;
import java.util.Map;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public final class ChatSettingsCommand implements CommandExecutor {

    private final ChatService chatService;
    private final ChatSettingsService settingsService;
    private final MessageFormatter formatter;

    public ChatSettingsCommand(
        ChatService chatService,
        ChatSettingsService settingsService,
        MessageFormatter formatter
    ) {
        this.chatService = chatService;
        this.settingsService = settingsService;
        this.formatter = formatter;
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!sender.hasPermission(ChatSettingsService.PERMISSION)) {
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

        new ChatSettingsMenu(
            player,
            this.settingsService,
            this.formatter
        ).open();
        return true;
    }
}
