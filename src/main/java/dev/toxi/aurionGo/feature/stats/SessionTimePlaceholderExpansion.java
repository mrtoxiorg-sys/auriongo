package dev.toxi.aurionGo.feature.stats;

import dev.toxi.aurionGo.util.TimeFormat;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

/**
 * Плейсхолдер {@code %session_time%}: наигранное время текущей сессии словами
 * («5 минут», «1 час 20 минут»). Считается по тем же правилам, что и /playtime:
 * пауза в AFK и при бездействии дольше idle-seconds, сброс при входе на сервер.
 */
public final class SessionTimePlaceholderExpansion extends PlaceholderExpansion {

    private final PlayerStatsService service;
    private final String pluginVersion;

    public SessionTimePlaceholderExpansion(
        PlayerStatsService service,
        String pluginVersion
    ) {
        this.service = service;
        this.pluginVersion = pluginVersion;
    }

    @Override
    public String getIdentifier() {
        return "session";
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
        if (!"time".equalsIgnoreCase(params)) {
            return null;
        }

        if (!(player instanceof Player online)) {
            return "";
        }

        return TimeFormat.sessionWords(this.service.sessionSeconds(online));
    }
}
