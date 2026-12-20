package dev.toxi.aurionGo.feature.stats;

import dev.toxi.aurionGo.command.ModuleDisabledCommand;
import dev.toxi.aurionGo.feature.stats.command.PlaytimeCommand;
import dev.toxi.aurionGo.feature.stats.command.StatsCommand;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.module.PluginModule;
import dev.toxi.aurionGo.shared.AurionContext;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;

public final class StatsModule implements PluginModule {

    private final AurionContext context;
    private PlayerStatsService service;
    private StatsListener listener;
    private SessionTimePlaceholderExpansion placeholderExpansion;
    private StreakPlaceholderExpansion streakPlaceholderExpansion;

    public StatsModule(AurionContext context) {
        this.context = context;
    }

    @Override
    public String id() {
        return "stats";
    }

    @Override
    public void enable() {
        this.service = new PlayerStatsService(this.context);
        this.context.serviceRegistry().register(PlayerStatsService.class, this.service);
        this.listener = new StatsListener(this.service);
        this.context
            .plugin()
            .getServer()
            .getPluginManager()
            .registerEvents(this.listener, this.context.plugin());

        PlaytimeCommand playtimeCommand = new PlaytimeCommand(this.service);
        StatsCommand statsCommand = new StatsCommand(this.service);
        registerCommand("playtime", playtimeCommand, playtimeCommand);
        registerCommand("stats", statsCommand, statsCommand);

        this.service.start();

        registerPlaceholderExpansion();

        // После /auriongo reload сессии онлайн-игроков нужно поднять заново,
        // иначе время и киллы перестанут учитываться до их перезахода.
        for (Player player : this.context
            .plugin()
            .getServer()
            .getOnlinePlayers()) {
            this.service.handleJoin(player);
        }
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

        if (this.placeholderExpansion != null) {
            this.placeholderExpansion.unregister();
            this.placeholderExpansion = null;
        }

        if (this.streakPlaceholderExpansion != null) {
            this.streakPlaceholderExpansion.unregister();
            this.streakPlaceholderExpansion = null;
        }

        if (this.service != null) {
            this.service.shutdown();
            this.service = null;
        }

        unregisterCommand("playtime", formatter);
        unregisterCommand("stats", formatter);
        this.context.serviceRegistry().unregister(PlayerStatsService.class);
    }

    private void registerPlaceholderExpansion() {
        if (
            this.context
                .plugin()
                .getServer()
                .getPluginManager()
                .getPlugin("PlaceholderAPI") ==
            null
        ) {
            return;
        }

        this.placeholderExpansion = new SessionTimePlaceholderExpansion(
            this.service,
            this.context.plugin().getPluginMeta().getVersion()
        );
        this.placeholderExpansion.register();
        this.streakPlaceholderExpansion = new StreakPlaceholderExpansion(
            this.service,
            this.context.plugin().getPluginMeta().getVersion()
        );
        this.streakPlaceholderExpansion.register();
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
        command.setTabCompleter(tabCompleter);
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
