package dev.toxi.aurionGo.feature.itemtools;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.DyeColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

public final class ShulkerColors {

    public static final List<DyeColor> COLORS = List.of(DyeColor.values());

    private static final Map<DyeColor, Material> MATERIALS =
        new EnumMap<>(DyeColor.class);
    private static final Map<Material, DyeColor> BY_MATERIAL =
        new EnumMap<>(Material.class);

    static {
        register(DyeColor.WHITE, Material.WHITE_SHULKER_BOX);
        register(DyeColor.ORANGE, Material.ORANGE_SHULKER_BOX);
        register(DyeColor.MAGENTA, Material.MAGENTA_SHULKER_BOX);
        register(DyeColor.LIGHT_BLUE, Material.LIGHT_BLUE_SHULKER_BOX);
        register(DyeColor.YELLOW, Material.YELLOW_SHULKER_BOX);
        register(DyeColor.LIME, Material.LIME_SHULKER_BOX);
        register(DyeColor.PINK, Material.PINK_SHULKER_BOX);
        register(DyeColor.GRAY, Material.GRAY_SHULKER_BOX);
        register(DyeColor.LIGHT_GRAY, Material.LIGHT_GRAY_SHULKER_BOX);
        register(DyeColor.CYAN, Material.CYAN_SHULKER_BOX);
        register(DyeColor.PURPLE, Material.PURPLE_SHULKER_BOX);
        register(DyeColor.BLUE, Material.BLUE_SHULKER_BOX);
        register(DyeColor.BROWN, Material.BROWN_SHULKER_BOX);
        register(DyeColor.GREEN, Material.GREEN_SHULKER_BOX);
        register(DyeColor.RED, Material.RED_SHULKER_BOX);
        register(DyeColor.BLACK, Material.BLACK_SHULKER_BOX);
    }

    private ShulkerColors() {
    }

    public static boolean isShulkerBox(Material material) {
        return (
            material == Material.SHULKER_BOX ||
            BY_MATERIAL.containsKey(material)
        );
    }

    public static boolean isShulkerBox(ItemStack item) {
        return item != null && !item.isEmpty() && isShulkerBox(item.getType());
    }

    public static Material materialFor(DyeColor color) {
        return MATERIALS.get(color);
    }

    public static DyeColor colorOf(Material material) {
        return BY_MATERIAL.get(material);
    }

    /**
     * Меняет только тип предмета (цвет шалкера). Имя, lore, компоненты и
     * содержимое контейнера переносятся вместе с данными предмета.
     */
    public static ItemStack recolor(ItemStack item, DyeColor color) {
        return item.withType(materialFor(color));
    }

    public static String hex(DyeColor color) {
        return String.format(
            Locale.ROOT,
            "#%06X",
            color.getColor().asRGB() & 0xFFFFFF
        );
    }

    private static void register(DyeColor color, Material material) {
        MATERIALS.put(color, material);
        BY_MATERIAL.put(material, color);
    }
}
