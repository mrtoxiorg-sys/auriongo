package dev.toxi.aurionGo.storage.stats;

import dev.toxi.aurionGo.storage.DatabaseManager;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class PlayerStatsRepository {

    private final DatabaseManager databaseManager;

    public PlayerStatsRepository(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Optional<PlayerStatsRecord> find(UUID uuid) throws SQLException {
        String sql = """
            SELECT uuid, playtime_seconds, streak_days, last_streak_day, kills, deaths, mob_kills
            FROM aurion_player_stats
            WHERE uuid = ?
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
                    new PlayerStatsRecord(
                        UUID.fromString(resultSet.getString("uuid")),
                        resultSet.getLong("playtime_seconds"),
                        resultSet.getInt("streak_days"),
                        resultSet.getLong("last_streak_day"),
                        resultSet.getInt("kills"),
                        resultSet.getInt("deaths"),
                        resultSet.getInt("mob_kills")
                    )
                );
            }
        }
    }

    public void save(PlayerStatsRecord record) throws SQLException {
        saveAll(List.of(record));
    }

    public void saveAll(Collection<PlayerStatsRecord> records)
        throws SQLException {
        if (records.isEmpty()) {
            return;
        }

        try (Connection connection = this.databaseManager.getConnection()) {
            connection.setAutoCommit(false);

            try {
                for (PlayerStatsRecord record : records) {
                    save(connection, record);
                }
                connection.commit();
            } catch (SQLException exception) {
                try {
                    connection.rollback();
                } catch (SQLException rollbackException) {
                    exception.addSuppressed(rollbackException);
                }
                throw exception;
            }
        }
    }

    private void save(Connection connection, PlayerStatsRecord record)
        throws SQLException {
        if (update(connection, record)) {
            return;
        }

        insert(connection, record);
    }

    private boolean update(
        Connection connection,
        PlayerStatsRecord record
    ) throws SQLException {
        String sql = """
            UPDATE aurion_player_stats
            SET playtime_seconds = ?, streak_days = ?, last_streak_day = ?,
                kills = ?, deaths = ?, mob_kills = ?
            WHERE uuid = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, record.playtimeSeconds());
            statement.setInt(2, record.streakDays());
            statement.setLong(3, record.lastStreakDay());
            statement.setInt(4, record.kills());
            statement.setInt(5, record.deaths());
            statement.setInt(6, record.mobKills());
            statement.setString(7, record.uuid().toString());
            return statement.executeUpdate() > 0;
        }
    }

    private void insert(
        Connection connection,
        PlayerStatsRecord record
    ) throws SQLException {
        String sql = """
            INSERT INTO aurion_player_stats (uuid, playtime_seconds, streak_days, last_streak_day, kills, deaths, mob_kills)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, record.uuid().toString());
            statement.setLong(2, record.playtimeSeconds());
            statement.setInt(3, record.streakDays());
            statement.setLong(4, record.lastStreakDay());
            statement.setInt(5, record.kills());
            statement.setInt(6, record.deaths());
            statement.setInt(7, record.mobKills());
            statement.executeUpdate();
        }
    }
}
