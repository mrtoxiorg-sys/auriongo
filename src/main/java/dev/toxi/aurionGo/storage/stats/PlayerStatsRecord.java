package dev.toxi.aurionGo.storage.stats;

import java.util.UUID;

public record PlayerStatsRecord(
        UUID uuid,
        long playtimeSeconds,
        int streakDays,
        long lastStreakDay,
        int kills,
        int deaths,
        int mobKills
) {
}
