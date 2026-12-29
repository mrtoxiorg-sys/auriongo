package dev.toxi.aurionGo.feature.stats;

import dev.toxi.aurionGo.config.ConfigFile;
import dev.toxi.aurionGo.config.StandardConfigs;
import dev.toxi.aurionGo.feature.afk.AfkService;
import dev.toxi.aurionGo.message.MessageFormatter;
import dev.toxi.aurionGo.shared.AurionContext;
import dev.toxi.aurionGo.storage.player.PlayerProfileRecord;
import dev.toxi.aurionGo.storage.player.PlayerProfileRepository;
import dev.toxi.aurionGo.storage.stats.PlayerStatsRecord;
import dev.toxi.aurionGo.storage.stats.PlayerStatsRepository;
import dev.toxi.aurionGo.util.TimeFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

/**
 * Наигранное время, серия заходов и боевая статистика.
 *
 * <p>Время идёт только пока игрок онлайн, не в АФК и двигался за последние
 * {@code playtime.idle-seconds} секунд. Значения копятся в памяти и сбрасываются
 * в БД по таймеру, при выходе игрока и при выключении плагина.</p>
 */
public final class PlayerStatsService {

    private static final long TICK_INTERVAL_TICKS = 20L;

    private final AurionContext context;
    private final PlayerStatsRepository repository;
    private final PlayerProfileRepository profileRepository;
    private final MessageFormatter messageFormatter;
    private final AfkService afkService;
    private final boolean countWhileAfk;
    private final long idleMillis;
    private final int saveIntervalSeconds;
    private final boolean streakEnabled;
    private final ConcurrentMap<UUID, Session> sessions = new ConcurrentHashMap<>();
    private BukkitTask tickTask;
    private BukkitTask saveTask;

    public PlayerStatsService(AurionContext context) {
        this.context = context;
        this.repository = context
            .serviceRegistry()
            .require(PlayerStatsRepository.class);
        this.profileRepository = context
            .serviceRegistry()
            .require(PlayerProfileRepository.class);
        this.messageFormatter = context
            .serviceRegistry()
            .require(MessageFormatter.class);
        this.afkService = context.serviceRegistry().find(AfkService.class);

        ConfigFile statsConfig = context.configManager().require(StandardConfigs.STATS);
        this.countWhileAfk = statsConfig
            .configuration()
            .getBoolean("playtime.count-while-afk", false);
        this.idleMillis =
            Math.max(0L, statsConfig.configuration().getLong("playtime.idle-seconds", 600L)) *
            1000L;
        this.saveIntervalSeconds = Math.max(
            10,
            statsConfig
                .configuration()
                .getInt("playtime.save-interval-seconds", 60)
        );
        this.streakEnabled = statsConfig
            .configuration()
            .getBoolean("streak.enabled", true);
    }

    public void start() {
        this.tickTask = this.context
            .plugin()
            .getServer()
            .getScheduler()
            .runTaskTimer(
                this.context.plugin(),
                this::tick,
                TICK_INTERVAL_TICKS,
                TICK_INTERVAL_TICKS
            );
        this.saveTask = this.context
            .plugin()
            .getServer()
            .getScheduler()
            .runTaskTimer(
                this.context.plugin(),
                this::flushDirty,
                this.saveIntervalSeconds * 20L,
                this.saveIntervalSeconds * 20L
            );
    }

    public void shutdown() {
        if (this.tickTask != null) {
            this.tickTask.cancel();
            this.tickTask = null;
        }

        if (this.saveTask != null) {
            this.saveTask.cancel();
            this.saveTask = null;
        }

        List<PlayerStatsRecord> records = new ArrayList<>();

        for (UUID uuid : new ArrayList<>(this.sessions.keySet())) {
            Session session = this.sessions.remove(uuid);

            if (session != null) {
                records.add(snapshot(uuid, session));
            }
        }

        saveBlocking(records);
    }

    public void handleJoin(Player player) {
        UUID uuid = player.getUniqueId();

        this.context
            .plugin()
            .getServer()
            .getScheduler()
            .runTaskAsynchronously(this.context.plugin(), task -> {
                PlayerStatsRecord loaded = null;

                try {
                    loaded = this.repository.find(uuid).orElse(null);
                } catch (Exception exception) {
                    warn("Не удалось загрузить статистику игрока " + player.getName(), exception);
                }

                PlayerStatsRecord existing = loaded;
                Session session = new Session();

                if (existing != null) {
                    session.playtimeSeconds = existing.playtimeSeconds();
                    session.streakDays = existing.streakDays();
                    session.lastStreakDay = existing.lastStreakDay();
                    session.kills = existing.kills();
                    session.deaths = existing.deaths();
                    session.mobKills = existing.mobKills();
                }

                session.lastMoveMillis = System.currentTimeMillis();
                updateStreak(session);

                this.context
                    .plugin()
                    .getServer()
                    .getScheduler()
                    .runTask(this.context.plugin(), syncTask -> {
                        if (!player.isOnline()) {
                            return;
                        }

                        this.sessions.put(uuid, session);
                        saveAsync(snapshot(uuid, session));
                    });
            });
    }

    public void handleQuit(Player player) {
        Session session = this.sessions.remove(player.getUniqueId());

        if (session != null) {
            saveAsync(snapshot(player.getUniqueId(), session));
        }
    }

    /**
     * Двигался ли игрок: считается только смена блока, повороты камеры игнорируются.
     */
    public void handleMove(Player player, Location from, Location to) {
        if (from == null || to == null) {
            return;
        }

        if (from.getWorld() != to.getWorld()) {
            recordMovement(player);
            return;
        }

        if (
            from.getBlockX() != to.getBlockX() ||
            from.getBlockY() != to.getBlockY() ||
            from.getBlockZ() != to.getBlockZ()
        ) {
            recordMovement(player);
        }
    }

    public void recordMovement(Player player) {
        Session session = this.sessions.get(player.getUniqueId());

        if (session != null) {
            session.lastMoveMillis = System.currentTimeMillis();
        }
    }

    public void recordKill(Player killer) {
        Session session = this.sessions.get(killer.getUniqueId());

        if (session == null) {
            return;
        }

        session.kills++;
        session.dirty = true;
    }

    public void recordDeath(Player victim) {
        Session session = this.sessions.get(victim.getUniqueId());

        if (session == null) {
            return;
        }

        session.deaths++;
        session.dirty = true;
    }

    public void recordMobKill(Player killer) {
        Session session = this.sessions.get(killer.getUniqueId());

        if (session == null) {
            return;
        }

        session.mobKills++;
        session.dirty = true;
    }

    /**
     * Наигранное время текущей сессии (с момента входа), в секундах.
     * Считается по тем же правилам, что и /playtime: пауза в AFK и при бездействии.
     */
    public long sessionSeconds(Player player) {
        Session session = this.sessions.get(player.getUniqueId());
        return session == null ? 0L : session.sessionSeconds;
    }

    /**
     * Текущая серия заходов игрока (дни), как в /stats.
     * До загрузки сессии (или для оффлайн-игрока) возвращает 0.
     */
    public int streakDays(Player player) {
        Session session = this.sessions.get(player.getUniqueId());
        return session == null ? 0 : session.streakDays;
    }

    public void sendPlaytime(CommandSender sender, String rawTarget) {
        sendPanel(sender, rawTarget, false);
    }

    public void sendStats(CommandSender sender, String rawTarget) {
        sendPanel(sender, rawTarget, true);
    }

    public Component renderNoPermission() {
        return this.messageFormatter.render("errors.no-permission", Map.of());
    }

    public Component renderPlayerOnly() {
        return this.messageFormatter.render("errors.player-only", Map.of());
    }

    public void sendUsage(CommandSender sender, String label) {
        sender.sendMessage(
            this.messageFormatter.render(
                "stats.usage",
                Map.of("command", label.toLowerCase())
            )
        );
    }

    private void tick() {
        long now = System.currentTimeMillis();

        for (Player player : Bukkit.getOnlinePlayers()) {
            Session session = this.sessions.get(player.getUniqueId());

            if (session == null) {
                continue;
            }

            if (!this.countWhileAfk && this.afkService != null && this.afkService.isAfk(player)) {
                continue;
            }

            if (this.idleMillis > 0L && now - session.lastMoveMillis >= this.idleMillis) {
                continue;
            }

            session.playtimeSeconds++;
            session.sessionSeconds++;
            session.dirty = true;
        }
    }

    private void flushDirty() {
        List<PlayerStatsRecord> records = new ArrayList<>();

        for (Map.Entry<UUID, Session> entry : this.sessions.entrySet()) {
            Session session = entry.getValue();

            if (!session.dirty) {
                continue;
            }

            session.dirty = false;
            records.add(snapshot(entry.getKey(), session));
        }

        if (!records.isEmpty()) {
            // Один UPDATE на каждого игрока в одном соединении и одной
            // транзакции: пачка не создаёт конкурирующие записи SQLite.
            saveAsync(records);
        }
    }

    private void updateStreak(Session session) {
        if (!this.streakEnabled) {
            return;
        }

        long today = LocalDate.now().toEpochDay();
        session.streakDays = nextStreak(
            session.streakDays,
            session.lastStreakDay,
            today
        );
        session.lastStreakDay = today;
    }

    /**
     * Серия заходов: заход в тот же день не увеличивает серию, заход на
     * следующий день — увеличивает, пропуск дня — сбрасывает к 1.
     */
    static int nextStreak(int currentStreak, long lastStreakDay, long today) {
        if (lastStreakDay == today) {
            return Math.max(currentStreak, 1);
        }

        if (lastStreakDay == today - 1L) {
            return Math.max(currentStreak, 0) + 1;
        }

        return 1;
    }

    private void sendPanel(CommandSender sender, String rawTarget, boolean fullPanel) {
        if (rawTarget == null || rawTarget.isBlank()) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(renderPlayerOnly());
                return;
            }

            sendFromSession(sender, player.getUniqueId(), player.getName(), true, fullPanel);
            return;
        }

        Player online = Bukkit.getPlayerExact(rawTarget);

        if (online != null) {
            sendFromSession(sender, online.getUniqueId(), online.getName(), true, fullPanel);
            return;
        }

        this.context
            .plugin()
            .getServer()
            .getScheduler()
            .runTaskAsynchronously(this.context.plugin(), task -> {
                Optional<PlayerProfileRecord> profile = Optional.empty();

                try {
                    profile = this.profileRepository.findByNickname(rawTarget);
                } catch (Exception exception) {
                    warn("Не удалось найти профиль игрока " + rawTarget, exception);
                }

                Optional<PlayerProfileRecord> found = profile;

                this.context
                    .plugin()
                    .getServer()
                    .getScheduler()
                    .runTask(this.context.plugin(), syncTask -> {
                        if (found.isEmpty()) {
                            sender.sendMessage(
                                this.messageFormatter.render(
                                    "stats.not-found",
                                    Map.of("player", rawTarget)
                                )
                            );
                            return;
                        }

                        PlayerProfileRecord record = found.get();
                        sendFromSession(
                            sender,
                            record.uuid(),
                            record.nickname(),
                            false,
                            fullPanel
                        );
                    });
            });
    }

    private void sendFromSession(
        CommandSender sender,
        UUID uuid,
        String nickname,
        boolean online,
        boolean fullPanel
    ) {
        Session session = online ? this.sessions.get(uuid) : null;

        if (session != null) {
            sendMessages(sender, nickname, view(session), fullPanel);
            return;
        }

        this.context
            .plugin()
            .getServer()
            .getScheduler()
            .runTaskAsynchronously(this.context.plugin(), task -> {
                StatsView loadedView = StatsView.EMPTY;

                try {
                    loadedView = this.repository
                        .find(uuid)
                        .map(record ->
                            new StatsView(
                                record.playtimeSeconds(),
                                record.streakDays(),
                                record.kills(),
                                record.deaths(),
                                record.mobKills()
                            )
                        )
                        .orElse(StatsView.EMPTY);
                } catch (Exception exception) {
                    warn("Не удалось прочитать статистику игрока " + nickname, exception);
                }

                StatsView result = loadedView;

                this.context
                    .plugin()
                    .getServer()
                    .getScheduler()
                    .runTask(
                        this.context.plugin(),
                        () -> sendMessages(sender, nickname, result, fullPanel)
                    );
            });
    }

    private void sendMessages(
        CommandSender sender,
        String nickname,
        StatsView view,
        boolean fullPanel
    ) {
        if (!fullPanel) {
            String viewerName = sender instanceof Player player
                ? player.getName()
                : null;

            if (viewerName == null || !viewerName.equalsIgnoreCase(nickname)) {
                sender.sendMessage(render("stats.header", Map.of("player", nickname)));
            }

            sender.sendMessage(
                render(
                    "stats.playtime-line",
                    Map.of(
                        "player", nickname,
                        "value", TimeFormat.human(view.playtimeSeconds())
                    )
                )
            );
            return;
        }

        sender.sendMessage(render("stats.header", Map.of("player", nickname)));
        sendLine(sender, "stats.line-playtime", TimeFormat.human(view.playtimeSeconds()));
        sendLine(sender, "stats.line-streak", String.valueOf(view.streakDays()));
        sendLine(sender, "stats.line-kills", String.valueOf(view.kills()));
        sendLine(sender, "stats.line-deaths", String.valueOf(view.deaths()));
        sendLine(sender, "stats.line-mob-kills", String.valueOf(view.mobKills()));
    }

    private void sendLine(CommandSender sender, String path, String value) {
        sender.sendMessage(render(path, Map.of("value", value)));
    }

    private Component render(String path, Map<String, String> placeholders) {
        return this.messageFormatter.render(path, placeholders);
    }

    private StatsView view(Session session) {
        return new StatsView(
            session.playtimeSeconds,
            session.streakDays,
            session.kills,
            session.deaths,
            session.mobKills
        );
    }

    private PlayerStatsRecord snapshot(UUID uuid, Session session) {
        return new PlayerStatsRecord(
            uuid,
            session.playtimeSeconds,
            session.streakDays,
            session.lastStreakDay,
            session.kills,
            session.deaths,
            session.mobKills
        );
    }

    private void saveAsync(PlayerStatsRecord record) {
        saveAsync(List.of(record));
    }

    private void saveAsync(List<PlayerStatsRecord> records) {
        if (records.isEmpty()) {
            return;
        }

        this.context
            .plugin()
            .getServer()
            .getScheduler()
            .runTaskAsynchronously(this.context.plugin(), task -> {
                try {
                    this.repository.saveAll(records);
                } catch (Exception exception) {
                    warnSaveFailure(records, exception);
                }
            });
    }

    private void saveBlocking(PlayerStatsRecord record) {
        saveBlocking(List.of(record));
    }

    private void saveBlocking(List<PlayerStatsRecord> records) {
        if (records.isEmpty()) {
            return;
        }

        try {
            this.repository.saveAll(records);
        } catch (Exception exception) {
            warnSaveFailure(records, exception);
        }
    }

    private void warnSaveFailure(
        List<PlayerStatsRecord> records,
        Exception exception
    ) {
        if (records.size() == 1) {
            warn(
                "Не удалось сохранить статистику игрока " +
                    records.get(0).uuid(),
                exception
            );
            return;
        }

        warn(
            "Не удалось сохранить статистику игроков (" +
                records.size() +
                " записей)",
            exception
        );
    }

    private void warn(String message, Exception exception) {
        this.context
            .plugin()
            .getLogger()
            .warning(message + ": " + exception.getMessage());
    }


    private record StatsView(
        long playtimeSeconds,
        int streakDays,
        int kills,
        int deaths,
        int mobKills
    ) {
        static final StatsView EMPTY = new StatsView(0L, 0, 0, 0, 0);
    }

    private static final class Session {
        private long playtimeSeconds;
        private long sessionSeconds;
        private int streakDays;
        private long lastStreakDay;
        private int kills;
        private int deaths;
        private int mobKills;
        private long lastMoveMillis;
        private boolean dirty;
    }
}
