package dev.toxi.aurionGo.feature.chat;

import dev.toxi.aurionGo.command.ModuleDisabledCommand;
import dev.toxi.aurionGo.feature.chat.command.BroadcastCommand;
import dev.toxi.aurionGo.feature.chat.command.ChatSettingsCommand;
import dev.toxi.aurionGo.feature.chat.command.IgnoreCommand;
import dev.toxi.aurionGo.feature.chat.command.MessageCommand;
import dev.toxi.aurionGo.feature.chat.command.ReplyCommand;
import dev.toxi.aurionGo.feature.chat.command.SpyCommand;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.module.PluginModule;
import dev.toxi.aurionGo.shared.AurionContext;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public final class ChatModule implements PluginModule {

    private final AurionContext context;
    private ChatService chatService;
    private ChatListener chatListener;
    private ChatSettingsListener chatSettingsListener;

    public ChatModule(AurionContext context) {
        this.context = context;
    }

    @Override
    public String id() {
        return "chat";
    }

    @Override
    public void enable() {
        this.chatService = new ChatService(this.context);
        this.context.serviceRegistry().register(ChatService.class, this.chatService);
        this.chatListener = new ChatListener(this.chatService);
        this.chatSettingsListener = new ChatSettingsListener();
        MessageFormatter formatter = this.context
            .serviceRegistry()
            .require(MessageFormatter.class);
        MessageCommand messageCommand = new MessageCommand(this.chatService);
        IgnoreCommand ignoreCommand = new IgnoreCommand(this.chatService);

        this.context
            .plugin()
            .getServer()
            .getPluginManager()
            .registerEvents(this.chatListener, this.context.plugin());
        this.context
            .plugin()
            .getServer()
            .getPluginManager()
            .registerEvents(this.chatSettingsListener, this.context.plugin());
        registerCommand("msg", messageCommand, messageCommand);
        registerCommand("ignore", ignoreCommand, ignoreCommand);
        registerCommand("r", new ReplyCommand(this.chatService), null);
        registerCommand("broadcast", new BroadcastCommand(this.chatService), null);
        registerCommand("spy", new SpyCommand(this.chatService), null);
        registerCommand(
            "chatsettings",
            new ChatSettingsCommand(
                this.chatService,
                this.chatService.chatSettings(),
                formatter
            ),
            null
        );
    }

    @Override
    public void disable() {
        MessageFormatter formatter = this.context
            .serviceRegistry()
            .require(MessageFormatter.class);

        if (this.chatListener != null) {
            HandlerList.unregisterAll(this.chatListener);
            this.chatListener = null;
        }

        closeOpenMenus();

        if (this.chatSettingsListener != null) {
            HandlerList.unregisterAll(this.chatSettingsListener);
            this.chatSettingsListener = null;
        }

        if (this.chatService != null) {
            this.context.serviceRegistry().unregister(ChatService.class);
            this.chatService.shutdown();
            this.chatService = null;
        }

        unregisterCommand("msg", formatter);
        unregisterCommand("ignore", formatter);
        unregisterCommand("r", formatter);
        unregisterCommand("broadcast", formatter);
        unregisterCommand("spy", formatter);
        unregisterCommand("chatsettings", formatter);
    }

    private void closeOpenMenus() {
        for (Player player : this.context
            .plugin()
            .getServer()
            .getOnlinePlayers()) {
            if (
                player.getOpenInventory().getTopInventory().getHolder() instanceof
                ChatSettingsMenu
            ) {
                player.closeInventory();
            }
        }
    }

    private void registerCommand(
        String name,
        CommandExecutor executor,
        TabCompleter tabCompleter
    ) {
        PluginCommand command = this.context.plugin().getCommand(name);

        if (command == null) {
            throw new IllegalStateException(
                "Missing command registration in plugin.yml: " + name
            );
        }

        command.setExecutor(executor);

        if (tabCompleter != null) {
            command.setTabCompleter(tabCompleter);
        }
    }

    private void unregisterCommand(String name, MessageFormatter formatter) {
        PluginCommand command = this.context.plugin().getCommand(name);

        if (command == null) {
            return;
        }

        command.setExecutor(new ModuleDisabledCommand(formatter));
        command.setTabCompleter(null);
    }
}
