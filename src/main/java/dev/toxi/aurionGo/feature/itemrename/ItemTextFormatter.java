package dev.toxi.aurionGo.feature.itemrename;

import dev.toxi.aurionGo.feature.chat.LegacyCodeTranslator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

/**
 * Парсит пользовательский текст для имени предмета и lore:
 * MiniMessage (включая {@code <gradient:#ffffff:#ffffff>}) и legacy-коды
 * вроде {@code &#ffffff} / {@code &c}.
 */
public final class ItemTextFormatter {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();
    private static final PlainTextComponentSerializer PLAIN_TEXT =
        PlainTextComponentSerializer.plainText();

    private ItemTextFormatter() {
    }

    public static Component parse(String input) {
        String prepared = LegacyCodeTranslator.toMiniMessage(
            input,
            true,
            false
        );

        return MINI_MESSAGE
            .deserialize(prepared)
            .decorationIfAbsent(
                TextDecoration.ITALIC,
                TextDecoration.State.FALSE
            );
    }

    public static int visibleLength(Component component) {
        String plain = PLAIN_TEXT.serialize(component);
        return plain.codePointCount(0, plain.length());
    }
}
