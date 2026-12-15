package dev.toxi.aurionGo;

import dev.toxi.aurionGo.bootstrap.AurionBootstrap;
import dev.toxi.aurionGo.feature.chat.ChatService;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

public final class AurionGo extends JavaPlugin {
    private static AurionGo instance;
    private AurionBootstrap bootstrap;

    /**
     * Текущий экземпляр плагина для API аддонов.
     */
    public static AurionGo getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        this.bootstrap = new AurionBootstrap(this);

        try {
            this.bootstrap.enable();
        } catch (Exception exception) {
            getLogger().log(Level.SEVERE, "Не удалось включить AurionGo.", exception);
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (this.bootstrap != null) {
            this.bootstrap.disable();
            this.bootstrap = null;
        }

        instance = null;
    }

    /**
     * Сервис чата (join/quit сообщения, личные сообщения) или {@code null}, если чат выключен.
     */
    public ChatService chatService() {
        return this.bootstrap == null ? null : this.bootstrap.chatService();
    }
}
