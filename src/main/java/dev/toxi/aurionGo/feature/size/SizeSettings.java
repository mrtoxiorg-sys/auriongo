package dev.toxi.aurionGo.feature.size;

import org.bukkit.configuration.file.FileConfiguration;

public record SizeSettings(
    double minSize,
    double maxSize,
    int transitionTicks
) {

    public static SizeSettings from(FileConfiguration configuration) {
        double min = configuration.getDouble("min-size", 0.5D);
        double max = configuration.getDouble("max-size", 2.0D);

        if (!Double.isFinite(min) || min <= 0.0D) {
            min = 0.5D;
        }

        if (!Double.isFinite(max) || max <= 0.0D) {
            max = 2.0D;
        }

        if (max < min) {
            max = min;
        }

        int transitionTicks = Math.max(
            0,
            configuration.getInt("transition-ticks", 20)
        );
        return new SizeSettings(min, max, transitionTicks);
    }
}
