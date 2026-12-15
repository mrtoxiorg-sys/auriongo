package dev.toxi.aurionGo.feature.chat;

import dev.toxi.aurionGo.message.MessageFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Небольшое меню /chatsettings: 9 цветов (коды 1-9), сброс на серый,
 * переключатель курсива и предпросмотр.
 */
public final class ChatSettingsMenu implements InventoryHolder {

    private static final int SIZE = 27;
    private static final int FIRST_COLOR_SLOT = 0;
    private static final int LAST_COLOR_SLOT = 8;
    private static final int RESET_SLOT = 11;
    private static final int ITALIC_SLOT = 13;
    private static final int PREVIEW_SLOT = 15;

    private final Player player;
    private final ChatSettingsService settings;
    private final MessageFormatter formatter;
    private Inventory inventory;

    public ChatSettingsMenu(
        Player player,
        ChatSettingsService settings,
        MessageFormatter formatter
    ) {
        this.player = player;
        this.settings = settings;
        this.formatter = formatter;
    }

    public void open() {
        Component title = this.formatter.render("chat-settings.title", Map.of());
        this.inventory = Bukkit.createInventory(this, SIZE, title);
        render();
        this.player.openInventory(this.inventory);
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    public void handleClick(int slot) {
        if (!this.settings.canUse(this.player)) {
            this.player.closeInventory();
            return;
        }

        if (slot >= FIRST_COLOR_SLOT && slot <= LAST_COLOR_SLOT) {
            this.settings.selectColor(
                this.player,
                slot - FIRST_COLOR_SLOT + 1
            );
            feedback("chat-settings.color-set-actionbar");
            render();
            return;
        }

        if (slot == RESET_SLOT) {
            this.settings.resetColor(this.player);
            feedback("chat-settings.color-reset-actionbar");
            render();
            return;
        }

        if (slot == ITALIC_SLOT) {
            boolean italic = this.settings.toggleItalic(this.player);
            feedback(
                italic
                    ? "chat-settings.italic-on-actionbar"
                    : "chat-settings.italic-off-actionbar"
            );
            render();
        }
    }

    private void render() {
        if (this.inventory == null) {
            return;
        }

        int selectedCode = this.settings.selectedColorCode(this.player);
        boolean italic = this.settings.italicEnabled(this.player);

        ItemStack filler = createItem(
            Material.GRAY_STAINED_GLASS_PANE,
            Component.space(),
            List.of()
        );

        for (int slot = 0; slot < SIZE; slot++) {
            this.inventory.setItem(slot, filler);
        }

        for (int code = 1; code <= ChatSettingsService.COLOR_COUNT; code++) {
            this.inventory.setItem(
                FIRST_COLOR_SLOT + code - 1,
                createColorItem(code, selectedCode)
            );
        }

        this.inventory.setItem(
            RESET_SLOT,
            createResetItem(selectedCode)
        );
        this.inventory.setItem(ITALIC_SLOT, createItalicItem(italic));
        this.inventory.setItem(
            PREVIEW_SLOT,
            createPreviewItem(selectedCode, italic)
        );
    }

    private ItemStack createColorItem(int colorCode, int selectedCode) {
        String hex = this.settings.colorHex(colorCode);
        String name = this.settings.colorName(colorCode);
        Component displayName = text(
            "chat-settings.color-name",
            Map.of(
                "hex",
                hex,
                "code",
                String.valueOf(colorCode),
                "name",
                name
            )
        );

        List<Component> lore = new ArrayList<>();
        lore.add(text("chat-settings.color-lore", Map.of()));

        if (selectedCode == colorCode) {
            lore.add(text("chat-settings.color-selected", Map.of()));
        }

        return createItem(colorMaterial(colorCode), displayName, lore);
    }

    private ItemStack createResetItem(int selectedCode) {
        List<Component> lore = new ArrayList<>();
        lore.add(text("chat-settings.reset-lore", Map.of()));

        if (selectedCode == 0) {
            lore.add(text("chat-settings.reset-selected", Map.of()));
        }

        return createItem(
            Material.GRAY_DYE,
            text("chat-settings.reset-name", Map.of()),
            lore
        );
    }

    private ItemStack createItalicItem(boolean italic) {
        String state = this.formatter.getOrDefault(
            italic
                ? "chat-settings.italic-enabled"
                : "chat-settings.italic-disabled",
            italic ? "включён" : "выключен"
        );

        return createItem(
            Material.FEATHER,
            text("chat-settings.italic-name", Map.of("state", state)),
            List.of(text("chat-settings.italic-lore", Map.of()))
        );
    }

    private ItemStack createPreviewItem(int selectedCode, boolean italic) {
        Component sample = text(
            "chat-settings.preview-text",
            Map.of("hex", this.settings.colorHex(selectedCode))
        );

        if (italic) {
            sample = sample.decoration(TextDecoration.ITALIC, true);
        }

        return createItem(
            Material.PAPER,
            text("chat-settings.preview-name", Map.of()),
            List.of(
                sample,
                text("chat-settings.preview-lore", Map.of())
            )
        );
    }

    private ItemStack createItem(
        Material material,
        Component displayName,
        List<Component> lore
    ) {
        ItemStack item = ItemStack.of(material);
        item.editMeta(meta -> {
            meta.itemName(displayName);
            meta.lore(lore);
        });
        return item;
    }

    private Component text(String path, Map<String, String> placeholders) {
        return this.formatter
            .render(path, placeholders)
            .decorationIfAbsent(
                TextDecoration.ITALIC,
                TextDecoration.State.FALSE
            );
    }

    private void feedback(String path) {
        this.player.sendActionBar(text(path, Map.of()));
    }

    private Material colorMaterial(int colorCode) {
        return switch (colorCode) {
            case 1 -> Material.BLUE_STAINED_GLASS_PANE;
            case 2 -> Material.GREEN_STAINED_GLASS_PANE;
            case 3 -> Material.CYAN_STAINED_GLASS_PANE;
            case 4 -> Material.RED_STAINED_GLASS_PANE;
            case 5 -> Material.PURPLE_STAINED_GLASS_PANE;
            case 6 -> Material.ORANGE_STAINED_GLASS_PANE;
            case 7 -> Material.LIGHT_GRAY_STAINED_GLASS_PANE;
            case 8 -> Material.GRAY_STAINED_GLASS_PANE;
            case 9 -> Material.LIGHT_BLUE_STAINED_GLASS_PANE;
            default -> Material.WHITE_STAINED_GLASS_PANE;
        };
    }
}
