package dev.toxi.aurionGo.feature.itemtools;

import dev.toxi.aurionGo.command.ModuleDisabledCommand;
import dev.toxi.aurionGo.feature.itemtools.command.HatCommand;
import dev.toxi.aurionGo.feature.itemtools.command.ShulkerColorCommand;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.module.PluginModule;
import dev.toxi.aurionGo.shared.AurionContext;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public final class ItemToolsModule implements PluginModule {

    private final AurionContext context;
    private ItemToolsService service;
    private ShulkerColorListener shulkerColorListener;

    public ItemToolsModule(AurionContext context) {
        this.context = context;
    }

    @Override
    public String id() {
        return "item-tools";
    }

    @Override
    public void enable() {
        this.service = new ItemToolsService(this.context);
        registerCommand("hat", new HatCommand(this.service));
        registerCommand(
            "shulkercolor",
            new ShulkerColorCommand(this.service)
        );
        this.shulkerColorListener = new ShulkerColorListener();
        this.context
            .plugin()
            .getServer()
            .getPluginManager()
            .registerEvents(
                this.shulkerColorListener,
                this.context.plugin()
            );
    }

    @Override
    public void disable() {
        MessageFormatter formatter = this.context
            .serviceRegistry()
            .require(MessageFormatter.class);

        closeOpenMenus();

        if (this.shulkerColorListener != null) {
            HandlerList.unregisterAll(this.shulkerColorListener);
            this.shulkerColorListener = null;
        }

        this.service = null;
        unregisterCommand("hat", formatter);
        unregisterCommand("shulkercolor", formatter);
    }

    private void registerCommand(
        String name,
        CommandExecutor executor
    ) {
        PluginCommand command = this.context.plugin().getCommand(name);

        if (command == null) {
            throw new IllegalStateException(
                "Missing command registration in plugin.yml: " + name
            );
        }

        command.setExecutor(executor);
    }

    private void unregisterCommand(String name, MessageFormatter formatter) {
        PluginCommand command = this.context.plugin().getCommand(name);

        if (command == null) {
            return;
        }

        command.setExecutor(new ModuleDisabledCommand(formatter));
        command.setTabCompleter(null);
    }

    private void closeOpenMenus() {
        for (Player player : this.context
            .plugin()
            .getServer()
            .getOnlinePlayers()) {
            if (
                player.getOpenInventory().getTopInventory().getHolder() instanceof
                ShulkerColorMenu
            ) {
                player.closeInventory();
            }
        }
    }
}
