package dev.toxi.aurionGo.feature.chat;

import dev.toxi.aurionGo.config.ConfigFile;
import dev.toxi.aurionGo.config.StandardConfigs;
import dev.toxi.aurionGo.feature.player.PlayerProfileService;
import dev.toxi.aurionGo.shared.AurionContext;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

/**
 * Настройки отображения своих сообщений в локальном чате.
 *
 * <p>По умолчанию текст серый (&amp;7). Игрок с правом
 * {@link #PERMISSION} может выбрать один из мягких оттенков для кодов 1-9
 * и включить курсив. Глобальный чат эти настройки не затрагивают.</p>
 */
public final class ChatSettingsService {

    public static final String PERMISSION =
        "auriongo.command.chat.chatsettings";
    public static final int COLOR_COUNT = 9;

    private static final String DEFAULT_COLOR_HEX = "#AAAAAA";
    private static final Map<Integer, String> FALLBACK_COLOR_HEX = Map.of(
        1,
        "#8AA9D6",
        2,
        "#8FBF9A",
        3,
        "#8AC7C7",
        4,
        "#D68F8F",
        5,
        "#B39CDB",
        6,
        "#E3C38A",
        7,
        "#B8B8B8",
        8,
        "#969696",
        9,
        "#93A8F0"
    );
    private static final Map<Integer, String> FALLBACK_COLOR_NAMES = Map.of(
        1,
        "Мягкий синий",
        2,
        "Мягкий зелёный",
        3,
        "Мягкий бирюзовый",
        4,
        "Мягкий красный",
        5,
        "Мягкий фиолетовый",
        6,
        "Мягкий золотой",
        7,
        "Мягкий серый",
        8,
        "Мягкий тёмно-серый",
        9,
        "Мягкий голубой"
    );

    private final ConfigFile chatConfig;
    private final PlayerProfileService playerProfileService;

    public ChatSettingsService(AurionContext context) {
        this.chatConfig = context.configManager().require(StandardConfigs.CHAT);
        this.playerProfileService = context
            .serviceRegistry()
            .require(PlayerProfileService.class);
    }

    public boolean canUse(Player player) {
        return player != null && player.hasPermission(PERMISSION);
    }

    public int selectedColorCode(Player player) {
        return this.playerProfileService.chatColorCode(player);
    }

    public boolean italicEnabled(Player player) {
        return this.playerProfileService.chatItalic(player);
    }

    public void selectColor(Player player, int colorCode) {
        if (colorCode < 1 || colorCode > COLOR_COUNT) {
            return;
        }

        this.playerProfileService.setChatColorCode(player, colorCode);
    }

    public void resetColor(Player player) {
        this.playerProfileService.setChatColorCode(player, 0);
    }

    public boolean toggleItalic(Player player) {
        return this.playerProfileService.toggleChatItalic(player);
    }

    public String colorHex(int colorCode) {
        if (colorCode == 0) {
            return normalizeHex(
                readString(
                    "chat-settings.default-color",
                    DEFAULT_COLOR_HEX
                ),
                DEFAULT_COLOR_HEX
            );
        }

        if (colorCode < 1 || colorCode > COLOR_COUNT) {
            return DEFAULT_COLOR_HEX;
        }

        String fallback = FALLBACK_COLOR_HEX.getOrDefault(
            colorCode,
            DEFAULT_COLOR_HEX
        );
        return normalizeHex(
            readString("chat-settings.colors." + colorCode + ".hex", fallback),
            fallback
        );
    }

    public String colorName(int colorCode) {
        if (colorCode < 1 || colorCode > COLOR_COUNT) {
            return "Серый";
        }

        return readString(
            "chat-settings.colors." + colorCode + ".name",
            FALLBACK_COLOR_NAMES.getOrDefault(colorCode, "Цвет " + colorCode)
        );
    }

    public TextColor textColor(int colorCode) {
        try {
            TextColor color = TextColor.fromHexString(colorHex(colorCode));
            return color == null ? NamedTextColor.GRAY : color;
        } catch (IllegalArgumentException exception) {
            return NamedTextColor.GRAY;
        }
    }

    /**
     * Окрашивает текст сообщения для локального канала. Цвет ставится только
     * там, где игрок не задал свой цвет явно (через право на цвета/MiniMessage).
     */
    public Component styleLocalMessage(Player sender, Component message) {
        int colorCode = 0;
        boolean italic = false;

        if (canUse(sender)) {
            colorCode = selectedColorCode(sender);
            italic = italicEnabled(sender);
        }

        return applyStyle(message, textColor(colorCode), italic);
    }

    static Component applyStyle(
        Component message,
        TextColor color,
        boolean italic
    ) {
        return message
            .colorIfAbsent(color)
            .decoration(TextDecoration.ITALIC, italic);
    }

    private String readString(String path, String fallback) {
        String value = this.chatConfig.configuration().getString(path);
        return value == null || value.isBlank() ? fallback : value;
    }

    private String normalizeHex(String raw, String fallback) {
        String candidate = raw == null ? "" : raw.trim();

        if (candidate.startsWith("#")) {
            candidate = candidate.substring(1);
        }

        if (!candidate.matches("[0-9a-fA-F]{6}")) {
            return fallback;
        }

        return "#" + candidate;
    }
}
