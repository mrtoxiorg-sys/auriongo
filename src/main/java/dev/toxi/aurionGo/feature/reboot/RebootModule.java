package dev.toxi.aurionGo.feature.reboot;

import dev.toxi.aurionGo.command.ModuleDisabledCommand;
import dev.toxi.aurionGo.feature.reboot.command.RebootCommand;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.module.PluginModule;
import dev.toxi.aurionGo.shared.AurionContext;
import org.bukkit.command.PluginCommand;

public final class RebootModule implements PluginModule {

    private final AurionContext context;
    private RebootService service;

    public RebootModule(AurionContext context) {
        this.context = context;
    }

    @Override
    public String id() {
        return "reboot";
    }

    @Override
    public void enable() {
        this.service = new RebootService(this.context);
        this.context.serviceRegistry().register(RebootService.class, this.service);

        RebootCommand command = new RebootCommand(
            this.service,
            this.context.serviceRegistry().require(MessageFormatter.class)
        );
        PluginCommand pluginCommand = this.context.plugin().getCommand("reboot");

        if (pluginCommand == null) {
            throw new IllegalStateException(
                "Missing command registration in plugin.yml: reboot"
            );
        }

        pluginCommand.setExecutor(command);
        pluginCommand.setTabCompleter(command);
    }

    @Override
    public void disable() {
        MessageFormatter formatter = this.context
            .serviceRegistry()
            .require(MessageFormatter.class);

        if (this.service != null) {
            this.service.shutdown();
            this.service = null;
        }

        PluginCommand command = this.context.plugin().getCommand("reboot");

        if (command != null) {
            command.setExecutor(new ModuleDisabledCommand(formatter));
            command.setTabCompleter(null);
        }

        this.context.serviceRegistry().unregister(RebootService.class);
    }
}
