package dev.toxi.aurionGo.api;

import dev.toxi.aurionGo.AurionGo;
import dev.toxi.aurionGo.feature.chat.ChatService;
import org.bukkit.entity.Player;

/**
 * Публичный API AurionGo для аддонов (например, AurionAdmin).
 *
 * <p>Методы рассчитаны на вызов с главного потока сервера. Если модуль чата
 * отключён, вызовы ничего не делают.</p>
 */
public final class AurionGoApi {

    private AurionGoApi() {
    }

    /**
     * Рассылает нативное сообщение о входе игрока по формату AurionGo.
     */
    public static void broadcastJoin(Player player) {
        ChatService chatService = chatService();

        if (chatService != null) {
            chatService.broadcastJoin(player);
        }
    }

    /**
     * Рассылает нативное сообщение о выходе игрока по формату AurionGo.
     */
    public static void broadcastQuit(Player player) {
        ChatService chatService = chatService();

        if (chatService != null) {
            chatService.broadcastQuit(player);
        }
    }

    private static ChatService chatService() {
        AurionGo plugin = AurionGo.getInstance();
        return plugin == null ? null : plugin.chatService();
    }
}
