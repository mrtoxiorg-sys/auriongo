package dev.toxi.aurionGo.bootstrap;

import dev.toxi.aurionGo.AurionGo;
import dev.toxi.aurionGo.command.AurionGoCommand;
import dev.toxi.aurionGo.config.ConfigManager;
import dev.toxi.aurionGo.config.StandardConfigs;
import dev.toxi.aurionGo.feature.afk.AfkModule;
import dev.toxi.aurionGo.feature.chat.ChatModule;
import dev.toxi.aurionGo.feature.chat.ChatService;
import dev.toxi.aurionGo.feature.gamemode.GameModeModule;
import dev.toxi.aurionGo.feature.integration.IntegrationModule;
import dev.toxi.aurionGo.feature.itemrename.ItemRenameModule;
import dev.toxi.aurionGo.feature.itemtools.ItemToolsModule;
import dev.toxi.aurionGo.feature.playermode.PlayerModeModule;
import dev.toxi.aurionGo.feature.player.PlayerDataModule;
import dev.toxi.aurionGo.feature.punishment.PunishmentModule;
import dev.toxi.aurionGo.feature.reboot.RebootModule;
import dev.toxi.aurionGo.feature.servermonitor.ServerMonitorModule;
import dev.toxi.aurionGo.feature.size.SizeModule;
import dev.toxi.aurionGo.feature.spectral.SpectralModule;
import dev.toxi.aurionGo.feature.stats.StatsModule;
import dev.toxi.aurionGo.feature.warn.WarnModule;
import dev.toxi.aurionGo.feature.world.WorldModule;
import dev.toxi.aurionGo.message.ConfigBackedMessageService;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.message.MessageService;
import dev.toxi.aurionGo.module.ModuleManager;
import dev.toxi.aurionGo.shared.AurionContext;
import dev.toxi.aurionGo.shared.ServiceRegistry;
import dev.toxi.aurionGo.storage.DatabaseManager;
import dev.toxi.aurionGo.storage.player.PlayerIgnoreRepository;
import dev.toxi.aurionGo.storage.player.PlayerHideSettingsRepository;
import dev.toxi.aurionGo.storage.player.PlayerProfileRepository;
import dev.toxi.aurionGo.storage.stats.PlayerStatsRepository;
import dev.toxi.aurionGo.storage.world.WorldCooldownRepository;
import org.bukkit.command.PluginCommand;

public final class AurionBootstrap {

    private final AurionGo plugin;
    private ConfigManager configManager;
    private ServiceRegistry serviceRegistry;
    private ModuleManager moduleManager;
    private DatabaseManager databaseManager;

    public AurionBootstrap(AurionGo plugin) {
        this.plugin = plugin;
    }

    public void enable() {
        this.configManager = new ConfigManager(this.plugin);
        this.configManager.register(StandardConfigs.CORE);
        this.configManager.register(StandardConfigs.MESSAGES);
        this.configManager.register(StandardConfigs.CHAT);
        this.configManager.register(StandardConfigs.AFK);
        this.configManager.register(StandardConfigs.GAMEMODES);
        this.configManager.register(StandardConfigs.PUNISHMENTS);
        this.configManager.register(StandardConfigs.WARNS);
        this.configManager.register(StandardConfigs.INTEGRATIONS);
        this.configManager.register(StandardConfigs.SERVER_MONITOR);
        this.configManager.register(StandardConfigs.WORLD);
        this.configManager.register(StandardConfigs.SIZE);
        this.configManager.register(StandardConfigs.SPECTRAL);
        this.configManager.register(StandardConfigs.STATS);
        this.configManager.register(StandardConfigs.REBOOT);

        this.serviceRegistry = new ServiceRegistry();
        this.serviceRegistry.register(ConfigManager.class, this.configManager);
        this.serviceRegistry.register(
            MessageService.class,
            new ConfigBackedMessageService(
                this.configManager.require(StandardConfigs.MESSAGES)
            )
        );
        this.serviceRegistry.register(
            MessageFormatter.class,
            new MessageFormatter(
                this.configManager.require(StandardConfigs.CORE),
                this.serviceRegistry.require(MessageService.class)
            )
        );
        this.databaseManager = new DatabaseManager(
            this.configManager.require(StandardConfigs.CORE)
        );
        this.databaseManager.initialize();
        this.serviceRegistry.register(
            DatabaseManager.class,
            this.databaseManager
        );
        this.serviceRegistry.register(
            PlayerProfileRepository.class,
            new PlayerProfileRepository(this.databaseManager)
        );
        this.serviceRegistry.register(
            PlayerHideSettingsRepository.class,
            new PlayerHideSettingsRepository(this.databaseManager)
        );
        this.serviceRegistry.register(
            PlayerIgnoreRepository.class,
            new PlayerIgnoreRepository(this.databaseManager)
        );
        this.serviceRegistry.register(
            PlayerStatsRepository.class,
            new PlayerStatsRepository(this.databaseManager)
        );
        this.serviceRegistry.register(
            WorldCooldownRepository.class,
            new WorldCooldownRepository(this.databaseManager)
        );

        AurionContext context = new AurionContext(
            this.plugin,
            this.configManager,
            this.serviceRegistry
        );
        this.moduleManager = new ModuleManager(context);
        this.moduleManager.register(new PlayerDataModule(context));
        this.moduleManager.register(new ChatModule(context));
        this.moduleManager.register(new ItemRenameModule(context));
        this.moduleManager.register(new ItemToolsModule(context));
        this.moduleManager.register(new AfkModule(context));
        // Статистика должна включаться после AFK: ей нужен AfkService для паузы времени.
        this.moduleManager.register(new StatsModule(context));
        this.moduleManager.register(new RebootModule(context));
        this.moduleManager.register(new GameModeModule(context));
        this.moduleManager.register(new PlayerModeModule(context));
        this.moduleManager.register(new SizeModule(context));
        this.moduleManager.register(new PunishmentModule(context));
        this.moduleManager.register(new WarnModule(context));
        this.moduleManager.register(new IntegrationModule(context));
        this.moduleManager.register(new ServerMonitorModule(context));
        this.moduleManager.register(new WorldModule(context));
        this.moduleManager.register(new SpectralModule(context));
        registerRootCommand();
        preloadShutdownClasses();
        this.moduleManager.enableAll();
    }

    public void reload() {
        ensureEnabled();
        this.moduleManager.disableAll();

        try {
            this.configManager.reloadAll();
            this.databaseManager.initialize();
            this.moduleManager.enableAll();
        } catch (Exception exception) {
            try {
                this.moduleManager.disableAll();
            } catch (Exception suppressed) {
                exception.addSuppressed(suppressed);
            }

            throw exception;
        }
    }

    public void disable() {
        if (this.moduleManager != null) {
            this.moduleManager.disableAll();
            this.moduleManager = null;
        }

        if (this.databaseManager != null) {
            this.databaseManager.close();
            this.databaseManager = null;
        }

        this.serviceRegistry = null;
        this.configManager = null;
    }

    /**
     * Возвращает сервис чата для API аддонов или {@code null}, если модуль чата отключён.
     */
    public ChatService chatService() {
        return this.serviceRegistry == null
            ? null
            : this.serviceRegistry.find(ChatService.class);
    }

    private void preloadShutdownClasses() {
        // ModuleDisabledCommand используется только при выключении модулей.
        // Грузим его заранее, чтобы на shutdown не зависеть от classloader'а.
        try {
            Class.forName(
                "dev.toxi.aurionGo.command.ModuleDisabledCommand",
                false,
                getClass().getClassLoader()
            );
        } catch (ClassNotFoundException exception) {
            this.plugin.getLogger().warning(
                "Класс ModuleDisabledCommand не найден в JAR: " + exception.getMessage()
            );
        }
    }

    private void registerRootCommand() {
        PluginCommand command = this.plugin.getCommand("auriongo");

        if (command == null) {
            throw new IllegalStateException(
                "Missing command registration in plugin.yml: auriongo"
            );
        }

        AurionGoCommand executor = new AurionGoCommand(
            this.plugin,
            this,
            this.serviceRegistry.require(MessageFormatter.class)
        );
        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }

    private void ensureEnabled() {
        if (
            this.moduleManager == null ||
            this.configManager == null ||
            this.databaseManager == null
        ) {
            throw new IllegalStateException("AurionGo еще не инициализирован.");
        }
    }
}
