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

    /**
     * Длительность словами для времени сессии: {@code 5 минут}, {@code 21 минута},
     * {@code 1 час 0 минут}, {@code 2 часа 5 минут}.
     */
    public static String sessionWords(long totalSeconds) {
        long totalMinutes = Math.max(0L, totalSeconds) / 60L;
        long hours = totalMinutes / 60L;
        long minutes = totalMinutes % 60L;
        String minutesWord = plural(minutes, "минута", "минуты", "минут");

        if (hours > 0L) {
            String hoursWord = plural(hours, "час", "часа", "часов");
            return hours + " " + hoursWord + " " + minutes + " " + minutesWord;
        }

        return minutes + " " + minutesWord;
    }

    private static String plural(long amount, String one, String few, String many) {
        long mod100 = amount % 100L;
        long mod10 = amount % 10L;

        if (mod100 >= 11L && mod100 <= 14L) {
            return many;
        }

        if (mod10 == 1L) {
            return one;
        }

        if (mod10 >= 2L && mod10 <= 4L) {
            return few;
        }

        return many;
    }
}
