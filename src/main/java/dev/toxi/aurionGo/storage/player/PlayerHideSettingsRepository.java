package dev.toxi.aurionGo.storage.player;

import dev.toxi.aurionGo.storage.DatabaseManager;
import dev.toxi.aurionGo.storage.DatabaseType;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.UUID;

public final class PlayerHideSettingsRepository {

    private final DatabaseManager databaseManager;

    public PlayerHideSettingsRepository(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Optional<HideFlags> find(UUID uuid) throws SQLException {
        String sql = """
            SELECT hide_join_leave_messages, hide_afk_messages
            FROM aurion_player_hide_settings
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
                    return Optional.empty();
                }

                return Optional.of(
                    new HideFlags(
                        resultSet.getBoolean("hide_join_leave_messages"),
                        resultSet.getBoolean("hide_afk_messages")
                    )
                );
            }
        }
    }

    public void save(
        UUID uuid,
        boolean hideJoinLeaveMessages,
        boolean hideAfkMessages
    ) throws SQLException {
        boolean sqlite = this.databaseManager.type() == DatabaseType.SQLITE;
        String sql = sqlite
            ? """
              INSERT INTO aurion_player_hide_settings
              (player_uuid, hide_join_leave_messages, hide_afk_messages)
              VALUES (?, ?, ?)
              ON CONFLICT(player_uuid) DO UPDATE SET
                hide_join_leave_messages = excluded.hide_join_leave_messages,
                hide_afk_messages = excluded.hide_afk_messages
              """
            : """
              INSERT INTO aurion_player_hide_settings
              (player_uuid, hide_join_leave_messages, hide_afk_messages)
              VALUES (?, ?, ?)
              ON DUPLICATE KEY UPDATE
                hide_join_leave_messages = ?,
                hide_afk_messages = ?
              """;

        try (
            Connection connection = this.databaseManager.getConnection();
            PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, uuid.toString());
            statement.setBoolean(2, hideJoinLeaveMessages);
            statement.setBoolean(3, hideAfkMessages);

            if (!sqlite) {
                statement.setBoolean(4, hideJoinLeaveMessages);
                statement.setBoolean(5, hideAfkMessages);
            }

            statement.executeUpdate();
        }
    }

    public record HideFlags(
        boolean hideJoinLeaveMessages,
        boolean hideAfkMessages
    ) {
    }
}
