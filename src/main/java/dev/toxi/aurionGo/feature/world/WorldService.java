package dev.toxi.aurionGo.feature.world;

import dev.toxi.aurionGo.config.StandardConfigs;
import dev.toxi.aurionGo.feature.chat.ChatService;
import dev.toxi.aurionGo.feature.player.PlayerProfileService;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.shared.AurionContext;
import dev.toxi.aurionGo.storage.world.WorldCooldownRepository;
import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class WorldService {

    public static final String COOLDOWN_BYPASS_PERMISSION =
        "auriongo.bypass.world.cooldown";
    private static final long MAX_FORWARDED_COOLDOWN_MILLIS = 86_400_000L;

    private final AurionContext context;
    private final MessageFormatter messageFormatter;
    private final WorldSettings settings;
    private final WorldSwitchGuard guard;
    private final WorldMessenger messenger;
    private final WorldCooldownRepository cooldownRepository;

    public WorldService(AurionContext context) {
        this.context = context;
        this.messageFormatter = context
            .serviceRegistry()
            .require(MessageFormatter.class);
        this.settings = WorldSettings.from(
            context.configManager().require(StandardConfigs.WORLD).configuration()
        );
        this.guard = new WorldSwitchGuard(this.settings);
        this.cooldownRepository = context
            .serviceRegistry()
            .require(WorldCooldownRepository.class);
        this.messenger = new WorldMessenger(
            context.plugin(),
            this::onCurrentServer,
            this::onRemoteCooldown
        );
    }

    public void enable() {
        this.messenger.register();
    }

    public void disable() {
        this.messenger.unregister();
        this.guard.clear();
    }

    public MessageFormatter formatter() {
        return this.messageFormatter;
    }

    public void markCombat(Player player) {
        this.guard.markCombat(player.getUniqueId());
    }

    public void forget(Player player) {
        this.guard.forget(player.getUniqueId());
    }

    public void requestLobby(Player player) {
        String lobbyServer = this.settings.lobbyServer();

        if (lobbyServer == null) {
            player.sendMessage(
                render("world.lobby-not-configured", Map.of())
            );
            return;
        }

        player.sendMessage(
            render(
                "world.connecting",
                Map.of(
                    "server",
                    this.settings.displayName(lobbyServer)
                )
            )
        );
        this.messenger.connect(player, lobbyServer);
    }

    public void requestSwitch(Player player) {
        if (!this.settings.isValid()) {
            player.sendMessage(render("world.invalid-config", Map.of()));
            return;
        }

        if (
            player.getWorld().getEnvironment() != World.Environment.NORMAL
        ) {
            player.sendMessage(render("world.overworld-only", Map.of()));
            return;
        }

        UUID uniqueId = player.getUniqueId();
        long now = System.currentTimeMillis();

        if (this.guard.isPending(uniqueId, now)) {
            player.sendMessage(render("world.lookup-pending", Map.of()));
            return;
        }

        if (rejectByTimer(player, "world.combat-block", this.guard.combatRemaining(uniqueId, now))) {
            return;
        }

        if (!player.hasPermission(COOLDOWN_BYPASS_PERMISSION)) {
            long storedUntil = loadCooldown(uniqueId);

            if (storedUntil > now) {
                this.guard.setCooldown(uniqueId, storedUntil);
            }

            long cooldownUntil = Math.max(
                this.guard.cooldownUntil(uniqueId, now),
                storedUntil
            );

            if (
                rejectByTimer(
                    player,
                    "world.cooldown",
                    WorldSwitchGuard.remainingSeconds(cooldownUntil, now)
                )
            ) {
                return;
            }
        }

        this.guard.markPending(uniqueId);
        player.sendMessage(render("world.checking", Map.of()));
        this.messenger.requestCurrentServer(player);
    }

    private boolean rejectByTimer(Player player, String path, long remainingSeconds) {
        if (remainingSeconds <= 0L) {
            return false;
        }

        player.sendMessage(
            render(path, Map.of("seconds", Long.toString(remainingSeconds)))
        );
        return true;
    }

    private void onRemoteCooldown(UUID uniqueId, long expiresAt) {
        long now = System.currentTimeMillis();

        if (
            expiresAt <= now ||
            expiresAt > now + MAX_FORWARDED_COOLDOWN_MILLIS
        ) {
            return;
        }

        this.guard.setCooldown(uniqueId, expiresAt);
        persistCooldown(uniqueId, expiresAt);
    }

    private long loadCooldown(UUID uniqueId) {
        try {
            return this.cooldownRepository.find(uniqueId);
        } catch (SQLException exception) {
            this.warnStorage(
                "Не удалось загрузить кулдаун /world игрока " + uniqueId,
                exception
            );
            return 0L;
        }
    }

    private void persistCooldown(UUID uniqueId, long expiresAt) {
        try {
            this.cooldownRepository.save(uniqueId, expiresAt);
        } catch (SQLException exception) {
            this.warnStorage(
                "Не удалось сохранить кулдаун /world игрока " + uniqueId,
                exception
            );
        }
    }

    private void warnStorage(String message, SQLException exception) {
        this.context
            .plugin()
            .getLogger()
            .warning(message + ": " + exception.getMessage());
    }

    private void onCurrentServer(Player player, String currentServer) {
        if (!this.guard.consumePending(player.getUniqueId())) {
            return;
        }

        if (!this.settings.contains(currentServer)) {
            player.sendMessage(
                render("world.unsupported-server", Map.of("server", currentServer))
            );
            return;
        }

        String targetServer = this.settings.nextServer(currentServer);

        if (targetServer == null) {
            player.sendMessage(render("world.invalid-config", Map.of()));
            return;
        }

        UUID uniqueId = player.getUniqueId();
        long expiresAt = this.guard.markCooldown(uniqueId);
        persistCooldown(uniqueId, expiresAt);
        this.messenger.forwardCooldown(player, uniqueId, expiresAt);
        player.sendMessage(
            render(
                "world.connecting",
                Map.of("server", this.settings.displayName(targetServer))
            )
        );
        announceSwitch(player, currentServer, targetServer);
        scheduleConnect(player, targetServer);
    }

    private void scheduleConnect(Player player, String targetServer) {
        UUID uniqueId = player.getUniqueId();

        this.context
            .plugin()
            .getServer()
            .getScheduler()
            .runTaskLater(
                this.context.plugin(),
                () -> connectIfOnline(uniqueId, targetServer),
                this.settings.connectDelayTicks()
            );
    }

    private void connectIfOnline(UUID uniqueId, String targetServer) {
        Player online = this.context.plugin().getServer().getPlayer(uniqueId);

        if (online == null || !online.isOnline()) {
            return;
        }

        this.messenger.connect(online, targetServer);
    }

    private void announceSwitch(
        Player player,
        String fromServer,
        String targetServer
    ) {
        PlayerProfileService profileService = optionalService(
            PlayerProfileService.class
        );

        if (profileService != null) {
            profileService.suppressNextJoinQuitForWorldSwitch(player);
        }

        ChatService chatService = optionalService(ChatService.class);

        if (chatService != null) {
            chatService.broadcastWorldSwitch(
                player,
                this.settings.displayName(fromServer),
                this.settings.displayName(targetServer)
            );
        }
    }

    private <T> T optionalService(Class<T> type) {
        try {
            return this.context.serviceRegistry().require(type);
        } catch (IllegalStateException exception) {
            return null;
        }
    }

    private Component render(String path, Map<String, String> placeholders) {
        return this.messageFormatter.render(path, placeholders);
    }
}
