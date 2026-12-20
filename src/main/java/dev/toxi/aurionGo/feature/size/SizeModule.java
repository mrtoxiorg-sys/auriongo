package dev.toxi.aurionGo.feature.size;

import dev.toxi.aurionGo.command.ModuleDisabledCommand;
import dev.toxi.aurionGo.feature.size.command.SizeCommand;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.module.PluginModule;
import dev.toxi.aurionGo.shared.AurionContext;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.event.HandlerList;

public final class SizeModule implements PluginModule {

    private final AurionContext context;
    private SizeService service;
    private SizeListener listener;

    public SizeModule(AurionContext context) {
        this.context = context;
    }

    @Override
    public String id() {
        return "size";
    }

    @Override
    public void enable() {
        this.service = new SizeService(this.context);
        this.listener = new SizeListener(this.service);
        this.context
            .plugin()
            .getServer()
            .getPluginManager()
            .registerEvents(this.listener, this.context.plugin());
        registerCommand("size", new SizeCommand(this.service));
    }

    @Override
    public void disable() {
        MessageFormatter formatter = this.context
            .serviceRegistry()
            .require(MessageFormatter.class);

        if (this.listener != null) {
            HandlerList.unregisterAll(this.listener);
            this.listener = null;
        }

        if (this.service != null) {
            this.service.shutdown();
            this.service = null;
        }

        unregisterCommand("size", formatter);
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
        command.setTabCompleter(null);
    }

    private void unregisterCommand(
        String name,
        MessageFormatter formatter
    ) {
        PluginCommand command = this.context.plugin().getCommand(name);

        if (command == null) {
            return;
        }

        command.setExecutor(new ModuleDisabledCommand(formatter));
        command.setTabCompleter(null);
    }
}
