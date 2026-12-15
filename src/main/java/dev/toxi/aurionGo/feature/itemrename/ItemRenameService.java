package dev.toxi.aurionGo.feature.itemrename;

import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.shared.AurionContext;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class ItemRenameService {

    public static final int MAX_NAME_LENGTH = 60;
    public static final int MAX_LORE_LENGTH = 120;
    public static final int MAX_LORE_LINES = 6;

    private final MessageFormatter messageFormatter;

    public ItemRenameService(AurionContext context) {
        this.messageFormatter = context
            .serviceRegistry()
            .require(MessageFormatter.class);
    }

    public void send(
        CommandSender sender,
        String path,
        Map<String, String> placeholders
    ) {
        sender.sendMessage(
            this.messageFormatter.render(path, placeholders)
        );
    }

    public void renameItem(Player player, String rawInput) {
        ItemStack item = player.getInventory().getItemInMainHand();

        if (item == null || item.isEmpty()) {
            send(player, "item-rename.no-item", Map.of());
            return;
        }

        Component parsed = parse(player, rawInput);

        if (parsed == null) {
            return;
        }

        int length = ItemTextFormatter.visibleLength(parsed);

        if (length > MAX_NAME_LENGTH) {
            send(
                player,
                "item-rename.name-too-long",
                Map.of(
                    "length",
                    String.valueOf(length),
                    "max",
                    String.valueOf(MAX_NAME_LENGTH)
                )
            );
            return;
        }

        if (!applyItemName(item, parsed)) {
            send(player, "item-rename.cannot-edit", Map.of());
            return;
        }

        player.getInventory().setItemInMainHand(item);
        send(player, "item-rename.item-renamed", Map.of());
    }

    public void renameLore(Player player, int lineNumber, String rawInput) {
        if (lineNumber < 1 || lineNumber > MAX_LORE_LINES) {
            sendInvalidLine(player);
            return;
        }

        ItemStack item = player.getInventory().getItemInMainHand();

        if (item == null || item.isEmpty()) {
            send(player, "item-rename.no-item", Map.of());
            return;
        }

        Component parsed = parse(player, rawInput);

        if (parsed == null) {
            return;
        }

        int length = ItemTextFormatter.visibleLength(parsed);

        if (length > MAX_LORE_LENGTH) {
            send(
                player,
                "item-rename.lore-too-long",
                Map.of(
                    "length",
                    String.valueOf(length),
                    "max",
                    String.valueOf(MAX_LORE_LENGTH)
                )
            );
            return;
        }

        if (!applyLoreLine(item, lineNumber - 1, parsed)) {
            send(player, "item-rename.cannot-edit", Map.of());
            return;
        }

        player.getInventory().setItemInMainHand(item);
        send(
            player,
            "item-rename.lore-renamed",
            Map.of("line", String.valueOf(lineNumber))
        );
    }

    public void sendInvalidLine(CommandSender sender) {
        send(
            sender,
            "item-rename.invalid-line",
            Map.of("max", String.valueOf(MAX_LORE_LINES))
        );
    }

    public static String joinArguments(String[] args, int fromIndex) {
        StringBuilder builder = new StringBuilder();

        for (int index = fromIndex; index < args.length; index++) {
            if (builder.length() > 0) {
                builder.append(' ');
            }
            builder.append(args[index]);
        }

        return builder.toString();
    }

    public static boolean applyItemName(ItemStack item, Component name) {
        return item.editMeta(meta -> meta.itemName(name));
    }

    public static boolean applyLoreLine(
        ItemStack item,
        int index,
        Component line
    ) {
        if (index < 0 || index >= MAX_LORE_LINES) {
            return false;
        }

        return item.editMeta(meta -> {
            List<Component> current = meta.lore();
            List<Component> updated = current == null
                ? new ArrayList<>()
                : new ArrayList<>(current);

            while (updated.size() <= index) {
                updated.add(Component.empty());
            }

            updated.set(index, line);
            meta.lore(updated);
        });
    }

    private Component parse(CommandSender sender, String rawInput) {
        try {
            return ItemTextFormatter.parse(rawInput);
        } catch (RuntimeException exception) {
            send(sender, "item-rename.invalid-format", Map.of());
            return null;
        }
    }
}
