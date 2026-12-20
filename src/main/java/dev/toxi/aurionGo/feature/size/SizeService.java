package dev.toxi.aurionGo.feature.size;

import dev.toxi.aurionGo.config.StandardConfigs;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.shared.AurionContext;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.scheduler.BukkitTask;

public final class SizeService {

    public static final String PERMISSION = "auriongo.size";
    public static final String OTHERS_PERMISSION = "auriongo.size.others";

    private final AurionContext context;
    private final MessageFormatter messageFormatter;
    private final SizeSettings settings;
    private final Map<UUID, SizeTransition> transitions = new HashMap<>();

    public SizeService(AurionContext context) {
        this.context = context;
        this.messageFormatter = context
            .serviceRegistry()
            .require(MessageFormatter.class);
        this.settings = SizeSettings.from(
            context.configManager().require(StandardConfigs.SIZE).configuration()
        );
    }

    public MessageFormatter formatter() {
        return this.messageFormatter;
    }

    public void applySize(
        CommandSender sender,
        Player target,
        String rawValue
    ) {
        Double requested = parseSize(rawValue);

        if (requested == null) {
            send(sender, "size.invalid-value", Map.of());
            return;
        }

        SizeLimits.Limits limits = SizeLimits.resolve(
            this.settings,
            grantedPermissions(target)
        );
        double applied = limits.clamp(requested);

        if (requested > limits.max()) {
            send(
                sender,
                "size.clamped-max",
                Map.of(
                    "max",
                    formatSize(limits.max()),
                    "applied",
                    formatSize(applied)
                )
            );
        } else if (requested < limits.min()) {
            send(
                sender,
                "size.clamped-min",
                Map.of(
                    "min",
                    formatSize(limits.min()),
                    "applied",
                    formatSize(applied)
                )
            );
        }

        if (!startTransition(target, applied)) {
            send(sender, "size.cannot-change", Map.of());
            return;
        }

        boolean self =
            sender instanceof Player actor &&
            actor.getUniqueId().equals(target.getUniqueId());
        String formattedSize = formatSize(applied);

        if (self) {
            send(
                target,
                "size.changed-self",
                Map.of("size", formattedSize)
            );
        } else {
            send(
                target,
                "size.changed-target",
                Map.of(
                    "actor",
                    sender.getName(),
                    "size",
                    formattedSize
                )
            );
            send(
                sender,
                "size.changed-other",
                Map.of(
                    "target",
                    target.getName(),
                    "size",
                    formattedSize
                )
            );
        }
    }

    public void finishTransition(Player player) {
        SizeTransition transition = this.transitions.remove(
            player.getUniqueId()
        );

        if (transition == null) {
            return;
        }

        transition.applyTarget(player);
        transition.cancelTask();
    }

    public void shutdown() {
        for (UUID uniqueId : new ArrayList<>(this.transitions.keySet())) {
            SizeTransition transition = this.transitions.remove(uniqueId);

            if (transition == null) {
                continue;
            }

            Player player = Bukkit.getPlayer(uniqueId);
            transition.applyTarget(player);
            transition.cancelTask();
        }
    }

    private boolean startTransition(Player player, double target) {
        AttributeInstance attribute = player.getAttribute(Attribute.SCALE);

        if (attribute == null) {
            return false;
        }

        SizeTransition previous = this.transitions.remove(
            player.getUniqueId()
        );

        if (previous != null) {
            previous.cancelTask();
        }

        double start = attribute.getBaseValue();
        int duration = this.settings.transitionTicks();

        if (duration <= 0 || Math.abs(target - start) < 1.0E-9D) {
            attribute.setBaseValue(target);
            return true;
        }

        SizeTransition transition = new SizeTransition(
            player.getUniqueId(),
            start,
            target,
            duration
        );
        this.transitions.put(player.getUniqueId(), transition);
        transition.start();
        return true;
    }

    private Set<String> grantedPermissions(Player player) {
        Set<String> permissions = new HashSet<>();

        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (info.getValue() && info.getPermission() != null) {
                permissions.add(info.getPermission());
            }
        }

        return permissions;
    }

    private void send(
        CommandSender sender,
        String path,
        Map<String, String> placeholders
    ) {
        sender.sendMessage(
            this.messageFormatter.render(path, placeholders)
        );
    }

    public static Double parseSize(String rawValue) {
        if (rawValue == null) {
            return null;
        }

        String normalized = rawValue.trim().replace(',', '.');

        try {
            double value = Double.parseDouble(normalized);

            if (!Double.isFinite(value) || value <= 0.0D) {
                return null;
            }

            return value;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    public static String formatSize(double value) {
        return BigDecimal.valueOf(value)
            .stripTrailingZeros()
            .toPlainString();
    }

    public static double valueAt(
        double start,
        double target,
        int elapsedTicks,
        int durationTicks
    ) {
        if (durationTicks <= 0 || elapsedTicks >= durationTicks) {
            return target;
        }

        if (elapsedTicks <= 0) {
            return start;
        }

        double progress = (double) elapsedTicks / (double) durationTicks;
        return start + (target - start) * progress;
    }

    private final class SizeTransition implements Runnable {

        private final UUID uniqueId;
        private final double start;
        private final double target;
        private final int durationTicks;
        private int elapsedTicks;
        private BukkitTask task;

        private SizeTransition(
            UUID uniqueId,
            double start,
            double target,
            int durationTicks
        ) {
            this.uniqueId = uniqueId;
            this.start = start;
            this.target = target;
            this.durationTicks = durationTicks;
        }

        private void start() {
            this.task = SizeService.this
                .context.plugin()
                .getServer()
                .getScheduler()
                .runTaskTimer(
                    SizeService.this.context.plugin(),
                    this,
                    1L,
                    1L
                );
        }

        @Override
        public void run() {
            Player player = Bukkit.getPlayer(this.uniqueId);

            if (player == null || !player.isOnline()) {
                SizeService.this.transitions.remove(this.uniqueId, this);
                cancelTask();
                return;
            }

            AttributeInstance attribute = player.getAttribute(Attribute.SCALE);

            if (attribute == null) {
                SizeService.this.transitions.remove(this.uniqueId, this);
                cancelTask();
                return;
            }

            this.elapsedTicks++;

            if (this.elapsedTicks >= this.durationTicks) {
                attribute.setBaseValue(this.target);
                SizeService.this.transitions.remove(this.uniqueId, this);
                cancelTask();
                return;
            }

            attribute.setBaseValue(
                valueAt(
                    this.start,
                    this.target,
                    this.elapsedTicks,
                    this.durationTicks
                )
            );
        }

        private void applyTarget(Player player) {
            if (player == null || !player.isOnline()) {
                return;
            }

            AttributeInstance attribute = player.getAttribute(Attribute.SCALE);

            if (attribute != null) {
                attribute.setBaseValue(this.target);
            }
        }

        private void cancelTask() {
            if (this.task != null) {
                this.task.cancel();
                this.task = null;
            }
        }
    }
}
