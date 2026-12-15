package dev.toxi.aurionGo.feature.itemrename;

import dev.toxi.aurionGo.command.ModuleDisabledCommand;
import dev.toxi.aurionGo.feature.itemrename.command.RenameItemCommand;
import dev.toxi.aurionGo.feature.itemrename.command.RenameLoreCommand;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.module.PluginModule;
import dev.toxi.aurionGo.shared.AurionContext;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;

public final class ItemRenameModule implements PluginModule {

    private final AurionContext context;
    private ItemRenameService service;

    public ItemRenameModule(AurionContext context) {
        this.context = context;
    }

    @Override
    public String id() {
        return "item-rename";
    }

    @Override
    public void enable() {
        this.service = new ItemRenameService(this.context);
        registerCommand(
            "renameitem",
            new RenameItemCommand(this.service)
        );
        registerCommand(
            "renamelore",
            new RenameLoreCommand(this.service)
        );
    }

    @Override
    public void disable() {
        MessageFormatter formatter = this.context
            .serviceRegistry()
            .require(MessageFormatter.class);

        this.service = null;
        unregisterCommand("renameitem", formatter);
        unregisterCommand("renamelore", formatter);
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
}
