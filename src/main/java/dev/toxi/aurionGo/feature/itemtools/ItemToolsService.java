package dev.toxi.aurionGo.feature.itemtools;

import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.shared.AurionContext;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.DyeColor;
import org.bukkit.command.CommandSender;

public final class ItemToolsService {

    private final MessageFormatter messageFormatter;

    public ItemToolsService(AurionContext context) {
        this.messageFormatter = context
            .serviceRegistry()
            .require(MessageFormatter.class);
    }

    public Component render(String path, Map<String, String> placeholders) {
        return this.messageFormatter.render(path, placeholders);
    }

    public void send(
        CommandSender sender,
        String path,
        Map<String, String> placeholders
    ) {
        sender.sendMessage(render(path, placeholders));
    }

    public String shulkerColorName(DyeColor color) {
        String key = color.name().toLowerCase(Locale.ROOT);
        String fallback =
            color.name().charAt(0) +
            color.name().substring(1).toLowerCase(Locale.ROOT);

        return this.messageFormatter.getOrDefault(
            "item-tools.shulker.colors." + key,
            fallback
        );
    }
}
