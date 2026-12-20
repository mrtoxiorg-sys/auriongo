package dev.toxi.aurionGo.feature.size;

import java.util.Collection;

/**
 * Лимиты размера: глобальные границы из size.yml и ограничения,
 * заданные правами {@code auriongo.size.max.<value>} /
 * {@code auriongo.size.min.<value>}.
 */
public final class SizeLimits {

    public static final String MAX_PREFIX = "auriongo.size.max.";
    public static final String MIN_PREFIX = "auriongo.size.min.";

    private SizeLimits() {
    }

    public static Limits resolve(
        SizeSettings settings,
        Collection<String> grantedPermissions
    ) {
        double globalMin = settings.minSize();
        double globalMax = settings.maxSize();
        Double permissionMax = null;
        Double permissionMin = null;

        for (String permission : grantedPermissions) {
            if (permission == null) {
                continue;
            }

            if (permission.startsWith(MAX_PREFIX)) {
                Double value = parseLimit(
                    permission.substring(MAX_PREFIX.length())
                );

                if (value != null) {
                    permissionMax = permissionMax == null
                        ? value
                        : Math.max(permissionMax, value);
                }
                continue;
            }

            if (permission.startsWith(MIN_PREFIX)) {
                Double value = parseLimit(
                    permission.substring(MIN_PREFIX.length())
                );

                if (value != null) {
                    permissionMin = permissionMin == null
                        ? value
                        : Math.min(permissionMin, value);
                }
            }
        }

        double effectiveMax = globalMax;
        double effectiveMin = globalMin;

        if (permissionMax != null) {
            effectiveMax = Math.min(effectiveMax, permissionMax);
        }

        if (permissionMin != null) {
            effectiveMin = Math.max(effectiveMin, permissionMin);
        }

        effectiveMax = clamp(effectiveMax, globalMin, globalMax);
        effectiveMin = clamp(effectiveMin, globalMin, globalMax);

        if (effectiveMin > effectiveMax) {
            effectiveMin = effectiveMax;
        }

        return new Limits(effectiveMin, effectiveMax);
    }

    private static Double parseLimit(String rawValue) {
        if (rawValue == null || rawValue.isEmpty()) {
            return null;
        }

        try {
            double value = Double.parseDouble(rawValue);

            if (!Double.isFinite(value) || value <= 0.0D) {
                return null;
            }

            return value;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    public record Limits(double min, double max) {

        public double clamp(double value) {
            return Math.max(this.min, Math.min(this.max, value));
        }
    }
}
