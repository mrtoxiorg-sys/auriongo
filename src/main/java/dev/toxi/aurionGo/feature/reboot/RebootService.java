package dev.toxi.aurionGo.feature.reboot;

import dev.toxi.aurionGo.config.ConfigFile;
import dev.toxi.aurionGo.config.StandardConfigs;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.shared.AurionContext;
import dev.toxi.aurionGo.util.TimeFormat;
import java.time.Duration;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Обратный отсчёт до перезагрузки сервера.
 *
 * <p>Старт — сообщение в чат. На отметках из {@code chat-marks} — дополнительное
 * сообщение. Последние {@code title-seconds} секунд каждый тик идут сообщение в чат,
 * титр на экране (5..1) и звук с растущим тоном. В конце игроков кикает и сервер
 * выключается ({@code action: shutdown}) или перезапускается ({@code action: restart}).</p>
 */
public final class RebootService {

    private final AurionContext context;
    private final MessageFormatter messageFormatter;
    private final int defaultSeconds;
    private final int maxSeconds;
    private final Set<Integer> chatMarks;
    private final int titleSeconds;
    private final boolean restartInsteadOfShutdown;
    private final String soundKey;
    private final float soundVolume;
    private BukkitTask task;
    private int remainingSeconds;
    private boolean finishing;

    public RebootService(AurionContext context) {
        this.context = context;
        this.messageFormatter = context
            .serviceRegistry()
            .require(MessageFormatter.class);

        ConfigFile config = context.configManager().require(StandardConfigs.REBOOT);
        this.defaultSeconds = Math.max(
            1,
            config.configuration().getInt("default-seconds", 30)
        );
        this.maxSeconds = Math.max(
            this.defaultSeconds,
            config.configuration().getInt("max-seconds", 86400)
        );
        this.chatMarks = new HashSet<>(
            config.configuration().getIntegerList("chat-marks")
        );
        this.titleSeconds = Math.max(
            1,
            config.configuration().getInt("title-seconds", 5)
        );
        this.restartInsteadOfShutdown = "restart".equalsIgnoreCase(
            config.configuration().getString("action", "shutdown")
        );
        this.soundKey = config
            .configuration()
            .getString("sound", "block.note_block.pling");
        this.soundVolume = (float) config
            .configuration()
            .getDouble("sound-volume", 1.0D);
    }

    public int defaultSeconds() {
        return this.defaultSeconds;
    }

    public int maxSeconds() {
        return this.maxSeconds;
    }

    public boolean isScheduled() {
        return this.task != null || this.finishing;
    }

    public int remainingSeconds() {
        return this.remainingSeconds;
    }

    public void schedule(int seconds) {
        cancelTask();
        this.finishing = false;
        this.remainingSeconds = seconds;
        broadcast("reboot.scheduled", Map.of("time", TimeFormat.human(seconds)));

        this.task = this.context
            .plugin()
            .getServer()
            .getScheduler()
            .runTaskTimer(this.context.plugin(), this::tick, 20L, 20L);

        // Если отсчёт короче окна титров, первая секунда иначе не попала бы на экран.
        if (seconds <= this.titleSeconds) {
            announceFinalSecond(seconds);
        }
    }

    public boolean cancel() {
        if (this.task == null && !this.finishing) {
            return false;
        }

        cancelTask();
        this.finishing = false;
        broadcast("reboot.cancelled", Map.of());
        return true;
    }

    public void shutdown() {
        cancelTask();
        this.finishing = false;
    }

    public void sendAlreadyScheduled(CommandSender sender) {
        sender.sendMessage(
            this.messageFormatter.render(
                "reboot.already-scheduled",
                Map.of("time", TimeFormat.human(this.remainingSeconds))
            )
        );
    }

    private void tick() {
        if (this.finishing) {
            return;
        }

        this.remainingSeconds--;

        if (this.remainingSeconds <= 0) {
            finish();
            return;
        }

        if (this.remainingSeconds <= this.titleSeconds) {
            announceFinalSecond(this.remainingSeconds);
            return;
        }

        if (this.chatMarks.contains(this.remainingSeconds)) {
            broadcast(
                "reboot.countdown",
                Map.of("seconds", String.valueOf(this.remainingSeconds))
            );
        }
    }

    private void announceFinalSecond(int seconds) {
        Component chat = render(
            "reboot.countdown",
            Map.of("seconds", String.valueOf(seconds))
        );
        Component titleMain = render(
            "reboot.title-main",
            Map.of("seconds", String.valueOf(seconds))
        );
        Component titleSub = render("reboot.title-subtitle", Map.of());
        Title title = Title.title(
            titleMain,
            titleSub,
            Title.Times.times(
                Duration.ZERO,
                Duration.ofMillis(900L),
                Duration.ofMillis(100L)
            )
        );
        float pitch = 1.0F + (this.titleSeconds - seconds) * 0.15F;

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(chat);
            player.showTitle(title);
            playSound(player, pitch);
        }

        Bukkit.getConsoleSender().sendMessage(chat);
    }

    private void finish() {
        cancelTask();
        this.finishing = true;
        broadcast("reboot.now", Map.of());
        Component kickMessage = render("reboot.kick", Map.of());

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.kick(kickMessage);
        }

        // Даём серверу секунду, чтобы дослать сообщения и обработать кики.
        Bukkit.getScheduler().runTaskLater(
            this.context.plugin(),
            this::performRestart,
            20L
        );
    }

    private void performRestart() {
        this.finishing = false;

        if (this.restartInsteadOfShutdown) {
            try {
                Bukkit.restart();
                return;
            } catch (Throwable throwable) {
                this.context
                    .plugin()
                    .getLogger()
                    .warning(
                        "Bukkit.restart() не сработал, выключаю сервер: " +
                        throwable.getMessage()
                    );
            }
        }

        Bukkit.shutdown();
    }

    private void playSound(Player player, float pitch) {
        if (this.soundKey == null || this.soundKey.isBlank()) {
            return;
        }

        try {
            player.playSound(
                Sound.sound(
                    Key.key(this.soundKey),
                    Sound.Source.MASTER,
                    this.soundVolume,
                    pitch
                )
            );
        } catch (Exception exception) {
            this.context
                .plugin()
                .getLogger()
                .warning(
                    "Не удалось воспроизвести звук перезагрузки \"" +
                    this.soundKey +
                    "\": " +
                    exception.getMessage()
                );
        }
    }

    private void broadcast(String path, Map<String, String> placeholders) {
        Component message = render(path, placeholders);

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.sendMessage(message);
        }

        Bukkit.getConsoleSender().sendMessage(message);
    }

    private Component render(String path, Map<String, String> placeholders) {
        return this.messageFormatter.render(path, placeholders);
    }

    private void cancelTask() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
    }
}
