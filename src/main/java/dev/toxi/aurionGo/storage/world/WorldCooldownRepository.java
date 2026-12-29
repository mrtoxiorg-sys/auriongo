package dev.toxi.aurionGo.storage.world;

import dev.toxi.aurionGo.storage.DatabaseManager;
import dev.toxi.aurionGo.storage.DatabaseType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.UUID;

public final class WorldCooldownRepository {

    private final DatabaseManager databaseManager;

    public WorldCooldownRepository(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public long find(UUID uuid) throws SQLException {
        String sql = """
            SELECT expires_at
            FROM aurion_world_cooldowns
            WHERE player_uuid = ?
            LIMIT 1
            """;

        try (
            Connection connection = this.databaseManager.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, uuid.toString());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    return 0L;
                }

                return resultSet.getLong("expires_at");
            }
        }
    }

    public void save(UUID uuid, long expiresAt) throws SQLException {
        boolean sqlite = this.databaseManager.type() == DatabaseType.SQLITE;
        String sql = sqlite
            ? """
              INSERT INTO aurion_world_cooldowns (player_uuid, expires_at)
              VALUES (?, ?)
              ON CONFLICT(player_uuid) DO UPDATE SET expires_at = excluded.expires_at
              """
            : """
              INSERT INTO aurion_world_cooldowns (player_uuid, expires_at)
              VALUES (?, ?)
              ON DUPLICATE KEY UPDATE expires_at = ?
              """;

        try (
            Connection connection = this.databaseManager.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, uuid.toString());
            statement.setLong(2, expiresAt);
            if (!sqlite) {
                statement.setLong(3, expiresAt);
            }
            statement.executeUpdate();
        }
    }
}
