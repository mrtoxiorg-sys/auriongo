package dev.toxi.aurionGo.util;

/**
 * Человекочитаемая длительность: {@code 45с}, {@code 1м 30с}, {@code 2ч 5м}, {@code 1д 2ч 3м}.
 */
public final class TimeFormat {

    private TimeFormat() {
    }

    public static String human(long totalSeconds) {
        long seconds = Math.max(0L, totalSeconds);
        long days = seconds / 86400L;
        long hours = (seconds % 86400L) / 3600L;
        long minutes = (seconds % 3600L) / 60L;
        long rest = seconds % 60L;

        if (days > 0L) {
            return days + "д " + hours + "ч " + minutes + "м";
        }

        if (hours > 0L) {
            return hours + "ч " + minutes + "м";
        }

        if (minutes > 0L) {
            return rest > 0L ? minutes + "м " + rest + "с" : minutes + "м";
        }

        return rest + "с";
    }
}
