package dev.toxi.aurionGo.feature.stats;

import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Плейсхолдер серии заходов из /stats: {@code %streak_days%}.
 * Значение берётся из текущей сессии игрока; для оффлайн-игрока — 0.
 */
public final class StreakPlaceholderExpansion extends PlaceholderExpansion {

    private final PlayerStatsService service;
    private final String pluginVersion;

    public StreakPlaceholderExpansion(
        PlayerStatsService service,
        String pluginVersion
    ) {
        this.service = service;
        this.pluginVersion = pluginVersion;
    }

    @Override
    public String getIdentifier() {
        return "streak";
    }

    @Override
    public String getAuthor() {
        return "nora";
    }

    @Override
    public String getVersion() {
        return this.pluginVersion;
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (
            params != null &&
            !params.isEmpty() &&
            !"days".equalsIgnoreCase(params)
        ) {
            return null;
        }

        if (!(player instanceof Player online)) {
            return "0";
        }

        return String.valueOf(this.service.streakDays(online));
    }
}
