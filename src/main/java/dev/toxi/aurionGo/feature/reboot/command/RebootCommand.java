package dev.toxi.aurionGo.feature.reboot.command;

import dev.toxi.aurionGo.feature.reboot.RebootService;
import dev.toxi.aurionGo.message.MessageFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

public final class RebootCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION = "auriongo.command.misc.reboot";
    private static final Pattern SINGLE = Pattern.compile(
        "(?i)^(\\d+)([sm]?)$"
    );
    private static final Pattern COMBINED = Pattern.compile(
        "(?i)^(\\d+)m(\\d+)s?$"
    );

    private final RebootService service;
    private final MessageFormatter messageFormatter;

    public RebootCommand(RebootService service, MessageFormatter messageFormatter) {
        this.service = service;
        this.messageFormatter = messageFormatter;
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(
                this.messageFormatter.render("errors.no-permission", Map.of())
            );
            return true;
        }

        if (args.length > 1) {
            sendUsage(sender, label);
            return true;
        }

        if (args.length == 1 && "cancel".equalsIgnoreCase(args[0])) {
            if (!this.service.cancel()) {
                sender.sendMessage(
                    this.messageFormatter.render("reboot.not-scheduled", Map.of())
                );
            }
            return true;
        }

        int seconds;

        if (args.length == 0) {
            seconds = this.service.defaultSeconds();
        } else {
            Integer parsed = parse(args[0]);

            if (parsed == null || parsed <= 0 || parsed > this.service.maxSeconds()) {
                sender.sendMessage(
                    this.messageFormatter.render(
                        "reboot.invalid-time",
                        Map.of("max", String.valueOf(this.service.maxSeconds()))
                    )
                );
                return true;
            }

            seconds = parsed;
        }

        if (this.service.isScheduled()) {
            this.service.sendAlreadyScheduled(sender);
            return true;
        }

        this.service.schedule(seconds);
        return true;
    }

    @Override
    public List<String> onTabComplete(
        CommandSender sender,
        Command command,
        String alias,
        String[] args
    ) {
        if (args.length != 1 || !sender.hasPermission(PERMISSION)) {
            return List.of();
        }

        String partial = args[0].toLowerCase(Locale.ROOT);
        return List.of("30s", "1m", "5m", "15m", "cancel")
            .stream()
            .filter(option -> option.startsWith(partial))
            .toList();
    }

    /**
     * Принимает {@code 30}, {@code 30s}, {@code 5m} и {@code 1m30s}.
     */
    static Integer parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }

        String value = raw.trim().toLowerCase(Locale.ROOT);
        Matcher combined = COMBINED.matcher(value);

        if (combined.matches()) {
            return safeSeconds(
                Integer.parseInt(combined.group(1)) * 60L +
                Integer.parseInt(combined.group(2))
            );
        }

        Matcher single = SINGLE.matcher(value);

        if (single.matches()) {
            long amount = Integer.parseInt(single.group(1));

            if ("m".equals(single.group(2))) {
                return safeSeconds(amount * 60L);
            }

            return safeSeconds(amount);
        }

        return null;
    }

    private static Integer safeSeconds(long seconds) {
        return seconds > Integer.MAX_VALUE ? null : (int) seconds;
    }

    private void sendUsage(CommandSender sender, String label) {
        sender.sendMessage(
            this.messageFormatter.render(
                "reboot.usage",
                Map.of("command", label.toLowerCase(Locale.ROOT))
            )
        );
    }
}
