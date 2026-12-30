package dev.toxi.aurionGo.feature.chat;

import dev.toxi.aurionGo.shared.AurionContext;
import dev.toxi.aurionGo.storage.DatabaseManager;
import dev.toxi.aurionGo.storage.player.PlayerIgnoreRepository;
import java.sql.SQLException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.bukkit.entity.Player;

public final class IgnoreService {

    private final AurionContext context;
    private final PlayerIgnoreRepository repository;
    private final DatabaseManager databaseManager;
    private final ConcurrentMap<UUID, ConcurrentMap<UUID, String>> ignoredByPlayer =
        new ConcurrentHashMap<>();

    public IgnoreService(AurionContext context) {
        this.context = context;
        this.repository = context
            .serviceRegistry()
            .require(PlayerIgnoreRepository.class);
        this.databaseManager = context
            .serviceRegistry()
            .require(DatabaseManager.class);
    }

    public boolean isIgnored(UUID ownerUuid, UUID authorUuid) {
        if (ownerUuid.equals(authorUuid)) {
            return false;
        }

        return ignoredByPlayer(ownerUuid).containsKey(authorUuid);
    }

    public ToggleResult toggle(Player owner, Player target) {
        UUID ownerUuid = owner.getUniqueId();
        UUID targetUuid = target.getUniqueId();
        ConcurrentMap<UUID, String> entries = ignoredByPlayer(ownerUuid);
        boolean currentlyIgnored = entries.containsKey(targetUuid);

        try {
            if (currentlyIgnored) {
                this.repository.delete(ownerUuid, targetUuid);
                entries.remove(targetUuid);
                this.databaseManager.checkpointSqlite();
                return new ToggleResult(true, false);
            }

            this.repository.insert(
                ownerUuid,
                targetUuid,
                target.getName()
            );
            entries.put(targetUuid, target.getName());
            this.databaseManager.checkpointSqlite();
            return new ToggleResult(true, true);
        } catch (SQLException exception) {
            this.context
                .plugin()
                .getLogger()
                .warning(
                    "Не удалось сохранить ignore игрока " +
                        owner.getName() +
                        ": " +
                        exception.getMessage()
                );
            return new ToggleResult(false, currentlyIgnored);
        }
    }

    private ConcurrentMap<UUID, String> ignoredByPlayer(UUID ownerUuid) {
        return this.ignoredByPlayer.computeIfAbsent(
            ownerUuid,
            uuid -> {
                ConcurrentMap<UUID, String> entries =
                    new ConcurrentHashMap<>();

                try {
                    entries.putAll(this.repository.findAllByPlayer(uuid));
                } catch (SQLException exception) {
                    this.context
                        .plugin()
                        .getLogger()
                        .warning(
                            "Не удалось загрузить ignore игрока " +
                                uuid +
                                ": " +
                                exception.getMessage()
                        );
                }

                return entries;
            }
        );
    }

    public void shutdown() {
        this.ignoredByPlayer.clear();
    }

    public record ToggleResult(boolean success, boolean ignored) {
    }
}
