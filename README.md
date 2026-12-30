# AurionGo

AurionGo is a modular Paper plugin built for the Aurion server.

It covers everything players and staff touch every day — chat, AFK, gamemodes, player modes, moderation, player data, server monitoring, and world switching — and keeps it all config-driven: no hardcoded messages, one `messages.yml` for localization, and a reusable theme palette.

## Features

### Chat
- MiniMessage chat formatting with legacy color translation (`&` / `§`), configurable per permission
- PlaceholderAPI support inside chat messages and formats
- Local channel with radius (default 150 blocks) and global channel with `!` prefix
- Local chat message color defaults to gray (`&7`); `/chatsettings` opens a small GUI with 9 soft colors (codes 1-9) and an italic toggle. The global channel is never recolored
- Action bar notice when nobody is around to hear the local message
- Private messages `/msg` (aliases `/tell`, `/m`, `/w`) with hover-to-write, reply tracking via `/r`, and configurable incoming-message sound
- `/ignore <player>` — toggle hiding that player's private, local and global chat; the ignored player still gets normal send confirmation and is not notified
- Ignore list is stored in `aurion_player_ignores`
- Self-notes by messaging yourself
- Staff message spy `/spy`
- Server-wide announcements `/broadcast` (alias `/ac`)
- Join / quit / world-switch messages with configurable formats
- InteractiveChat compatibility hooks
- Muted players cannot chat, and muted command execution is blocked

### AFK
- `/afk` toggle with server announcements
- Automatic AFK after a configurable idle period (`auto-afk.idle-seconds`)
- Activity tracking (movement, chat, interactions) wakes players up automatically
- PlaceholderAPI expansion `%auriongo_afk%` with configurable online/AFK indicators
- AFK announcements respect player hide settings and vanished (SuperVanish) players

### Player data
- Player profiles stored in SQLite, MySQL, or MariaDB: UUID, nickname, IP history, first/last join, hide settings, spy state
- First-join announcement
- `/checkplayer <nick>` — full profile with punishment statistics (active/total per type)
- `/checkips <ip>` — alt account detection from IP history
- `/hide <joinleavemsg|afkmsg>` — per-player hiding of system messages; flags are stored in `aurion_player_hide_settings` and are not overwritten by other profile settings
- `/togglenametag` — hide your nametag above your head (scoreboard teams with TAB API support)
- `auriongo.bypass.nametag` — see nametags of players who hid them

### Punishments
- `/ban`, `/kick`, `/mute`, `/warn` with duration parsing (e.g. `30d`, `12h`, `45m`, `10s`) and optional reason; permanent punishments supported
- Removal commands `/unban`, `/unmute`, `/unwarn` by nickname or punishment ID
- Paginated lists `/banlist`, `/mutelist`, `/warnlist` with hover details and interactive page navigation
- Nickname search `/banlistsearch`, `/warnlistsearch` (partial match)
- Global broadcasts on apply and remove with hoverable `[ПОДРОБНЕЕ]` details
- Ban screen shown on login attempt, kick screen on disconnect
- Notification when a banned player tries to join
- Mute blocks chat and a configurable list of commands (`me`, `msg`, `tell`, `m`, `w`, `r`, `do`, ...)
- Mute sync with Simple Voice Chat — muted players cannot talk in voice either

### Gamemode
- `/gamemode` / `/gm` plus shortcuts `/gmc`, `/gms`, `/gmsp`, `/gma`, with optional target player
- Staff notifications on gamemode changes (`auriongo.command.misc.gamemode.notify`)

### Player modes
- `/god [player]` — toggle invulnerability for yourself or another player
- `/fly [player]` — toggle flight for yourself or another player
- Staff notifications on god/fly changes (`auriongo.command.misc.playermode.notify`)

### Player size
- `/size <value>` — изменить свой размер через атрибут `minecraft:scale`; значение меняется плавно (`transition-ticks` в `size.yml`)
- `/size <nick> <value>` — изменить размер другого игрока; нужно отдельное право `auriongo.size.others`
- Основное право `auriongo.size` по умолчанию не выдаётся
- Глобальные границы задаются в `size.yml` (`min-size`, `max-size`)
- Индивидуальные/групповые границы — права `auriongo.size.max.<value>` и `auriongo.size.min.<value>`; действует более строгий предел из прав и конфига
- Если запросить размер выше/ниже допустимого, игрок получает сообщение с допустимым пределом, а размер выставляется на этот предел

### Statistics
- `/playtime [player]` — наигранное время; время не идёт, пока игрок в `/afk` или не двигался дольше 10 минут (`stats.yml`)
- `/stats [player]` — панель в чате: наигранное время, серия заходов подряд (🔥), убийства игроков, смерти, убийства мобов
- Серия заходов считается по дням: заход на следующий день +1, пропуск дня сбрасывает к 1
- Placeholder `%session_time%` — время текущей сессии словами (`5 минут`, `1 час 20 минут`), пауза в AFK и при бездействии, как у `/playtime`
- Placeholder `%streak_days%` — текущая серия заходов в днях, как в `/stats`; для оффлайн-игрока — `0`
- Данные лежат в таблице `aurion_player_stats` и копятся в памяти: сброс в БД раз в минуту, при выходе игрока и при выключении плагина

### Item rename
- `/renameitem <новое имя>` — переименовать предмет в основной руке; поддерживаются MiniMessage (`<gradient:#ffffff:#ffffff>`, `<#ffffff>`), legacy-коды и hex `&#ffffff`; до 60 видимых символов
- `/renamelore <1-6> <текст>` — изменить строку lore предмета в основной руке; форматирование то же, что у `/renameitem`; до 120 видимых символов; если строки ещё нет, lore дополняется пустыми строками до нужного номера
- Права отдельные, по умолчанию не выдаются: `auriongo.command.item.renameitem` и `auriongo.command.item.renamelore`

### Item tools
- `/hat` — надеть предмет из основной руки на голову; если на голове уже есть предмет, он меняется местами с предметом в руке
- `/shulkercolor` — открыть GUI с 16 цветами шалкеров и перекрасить шалкер из основной или второй руки; имя, lore, компоненты и содержимое контейнера сохраняются
- Права отдельные: `auriongo.command.item.hat` и `auriongo.command.item.shulkercolor` (по умолчанию `op`)

### Restart
- `/reboot [time|cancel]` — перезагрузка сервера с обратным отсчётом: `30`, `45s`, `5m`, `1m30s`; без аргумента — 30 секунд
- Старт и дополнительные отметки из `reboot.yml` (`chat-marks`: 60/30/15/10) пишутся в чат
- Последние 5 секунд — отсчёт `5..1` титром на экране, сообщением в чате и звуком с растущим тоном
- В конце игроков кикает с сообщением, затем сервер выключается (`action: shutdown`) или перезапускается (`action: restart`, нужен рабочий `restart-script` в `spigot.yml`)

### Server monitor
- Toggleable scoreboard with TPS, MSPT, RAM, CPU, online players, and average ping
- Fully configurable title, lines, and sample/render intervals

### World switching
- `/world` — switch between two configured BungeeCord servers with pretty display names; works only from the Overworld (`NORMAL` environment)
- `/hub` (alias `/lobby`) — connect the player to `lobby-server` from `world.yml`
- Cooldown, combat tag blocking (damage-based), connect delay, and 5-second lookup timeout
- `/world` cooldown persists in the database and is forwarded to other backend servers through the proxy
- `auriongo.bypass.world.cooldown` — ignore the `/world` cooldown (combat blocking still applies)
- Portal particles and teleport sound on switch
- World-switch chat message, join/quit messages suppressed on switch to avoid spam

### Integrations
- **PlaceholderAPI** — chat formats, join/quit messages, `%auriongo_afk%` expansion
- **Simple Voice Chat** — mute mirroring
- **SuperVanish** — vanished players stay hidden from local chat, AFK announcements, and local recipient checks
- **TAB** — nametag hiding via the TAB API
- **InteractiveChat** — chat compatibility hooks
- **DiscordSRV** — declared as a soft dependency (hooks reserved for future releases)

## Commands and permissions

Each command has exactly one permission node. **One command = one permission.**

### Chat

| Command | Permission | Default |
|---|---|---|
| `/msg`, `/tell`, `/m`, `/w` | `auriongo.command.chat.msg` | everyone |
| `/ignore <player>` | `auriongo.command.chat.ignore` | everyone |
| `/r` | `auriongo.command.chat.reply` | everyone |
| `/broadcast`, `/ac` | `auriongo.command.chat.broadcast` | op |
| `/spy` | `auriongo.command.chat.spy` | op |
| legacy colors in chat | `auriongo.command.chat.color` | op |
| MiniMessage tags in chat | `auriongo.command.chat.minimessage` | op |
| `/chatsettings` | `auriongo.command.chat.chatsettings` | op |

### Player data

| Command | Permission | Default |
|---|---|---|
| `/checkplayer <nick>` | `auriongo.command.misc.checkplayer` | op |
| `/checkips <ip>` | `auriongo.command.misc.checkips` | op |
| `/hide <joinleavemsg\|afkmsg>` | `auriongo.command.misc.hide` | op |
| `/togglenametag` | `auriongo.command.misc.togglenametag` | op |
| see hidden nametags | `auriongo.bypass.nametag` | op |

### AFK and misc

| Command | Permission | Default |
|---|---|---|
| `/afk` | `auriongo.command.misc.afk` | everyone |
| `/auriongo reload` | `auriongo.command.misc.reload` | op |
| `/servermonitor` | `auriongo.command.misc.servermonitor` | op |
| `/world` | `auriongo.command.misc.world` | everyone |
| `/world` without cooldown | `auriongo.bypass.world.cooldown` | op |
| `/hub`, `/lobby` | `auriongo.command.misc.hub` | everyone |
| `/playtime [player]` | `auriongo.command.misc.playtime` | everyone |
| `/stats [player]` | `auriongo.command.misc.stats` | everyone |
| `/playtime <player>`, `/stats <player>` | `auriongo.command.misc.stats.others` | op |
| `/reboot [time|cancel]` | `auriongo.command.misc.reboot` | op |
| `/gamemode`, `/gm`, `/gmc`, `/gms`, `/gmsp`, `/gma` | `auriongo.command.misc.gamemode` | op |
| gamemode change notifications | `auriongo.command.misc.gamemode.notify` | op |
| `/god [player]` | `auriongo.command.misc.god` | op |
| `/fly [player]` | `auriongo.command.misc.fly` | op |
| god/fly change notifications | `auriongo.command.misc.playermode.notify` | op |
| `/size <значение>` | `auriongo.size` | none |
| `/size <ник> <значение>` | `auriongo.size.others` (вместе с `auriongo.size`) | none |

### Punishments

| Command | Permission | Default |
|---|---|---|
| `/ban` | `auriongo.command.punishment.ban` | op |
| `/banlist` | `auriongo.command.punishment.banlist` | op |
| `/banlistsearch <nick>` | `auriongo.command.punishment.banlist` | op |
| `/unban` | `auriongo.command.punishment.unban` | op |
| `/kick` | `auriongo.command.punishment.kick` | op |
| `/mute` | `auriongo.command.punishment.mute` | op |
| `/mutelist` | `auriongo.command.punishment.mutelist` | op |
| `/unmute` | `auriongo.command.punishment.unmute` | op |
| `/warn` | `auriongo.command.punishment.warn` | op |
| `/warnlist` | `auriongo.command.punishment.warnlist` | op |
| `/warnlistsearch <nick>` | `auriongo.command.punishment.warnlist` | op |
| `/unwarn` | `auriongo.command.punishment.unwarn` | op |

### Items

| Command | Permission | Default |
|---|---|---|
| `/renameitem <новое имя>` | `auriongo.command.item.renameitem` | none |
| `/renamelore <1-6> <текст>` | `auriongo.command.item.renamelore` | none |
| `/hat` | `auriongo.command.item.hat` | op |
| `/shulkercolor` | `auriongo.command.item.shulkercolor` | op |

## Placeholders

| Placeholder | Description |
|---|---|
| `%auriongo_afk%` | `&6⌚` (configurable) when the player is AFK, empty string otherwise |
| `%session_time%` | Time in the current session in words: `5 минут`, `1 час 20 минут` (same pause rules as `/playtime`) |
| `%streak_days%` | Current join streak in days, same value as `/stats` (0 for an offline player) |

## Configuration

The plugin is built around configs. Every module can be toggled in `config.yml` under `modules`.

- `config.yml` — module toggles, storage backend, global theme palette
- `messages.yml` — all player-facing messages and visible formatting
- `chat.yml` — chat parsing, channels, join/quit messages, private-message sound
- `chat.yml` → `chat-settings` — local-chat palette (9 soft shades for codes 1-9) and the default gray
- `afk.yml` — auto-AFK idle time and the `%auriongo_afk%` indicator
- `punishments.yml` — broadcasts, list page size, mute settings (voice sync, blocked commands)
- `gamemodes.yml` — gamemode command settings
- `servermonitor.yml` — scoreboard title, lines, and update intervals
- `integrations.yml` — PlaceholderAPI and Simple Voice Chat hooks
- `world.yml` — switchable servers, display names, cooldown, combat block
- `size.yml` — global `min-size` / `max-size` limits and smooth transition duration
- `stats.yml` — playtime counting (AFK pause, idle threshold, save interval) and join streak
- `reboot.yml` — countdown timings, on-screen title seconds, sound and restart action
- `warns.yml` — reserved for the upcoming warn escalation system

Theme colors are defined in `config.yml`:

```yml
theme:
  fcolors:
    "1": gradient:#ffffff:#ffffff
    "2": gradient:#4FD6FF:#D7F4FA
    "3": color:#A9A9A9
    "4": color:#FFFAFA
```

Swap them to solid colors or gradients, then reuse them in `messages.yml` with tags like `<fcolor>` or `<fcolor:2>`.

## Storage

- SQLite (default), MySQL, and MariaDB backends, selected in `config.yml`
- SQLite uses WAL mode and waits up to `storage.sqlite.busy-timeout-ms` (10 seconds by default) for concurrent writes instead of failing with `SQLITE_BUSY`
- JDBC drivers are loaded by Paper from `plugin.yml` (`libraries`)
- Tables: `aurion_players`, `aurion_player_hide_settings`, `aurion_player_ip_history`, `aurion_player_ignores`, `aurion_punishments`, `aurion_player_stats`, `aurion_world_cooldowns`

## Tech notes

- Platform: Paper `26.3` (`io.papermc.paper:paper-api:26.3.build.273-stable`, `compileOnly`)
- Java: `25` (Gradle toolchain, `--release 25`)
- Build: Gradle 9.9.4 (wrapper included)
- Optional hooks: PlaceholderAPI `2.12.3`, TAB-API `6.2.1` (both `compileOnly`)
- JDBC drivers (loaded through `plugin.yml` → `libraries`): sqlite-jdbc `3.55.0.0`,
  mariadb-java-client `4.0.0`, mysql-connector-j `26.10.0`
- `plugin.yml` was double-encoded (UTF-8 text stored as CP1251 mojibake); it is now plain
  UTF-8 again, so command/permission descriptions show Cyrillic instead of garbage

### Ported from 1.21.11 to 26.3

API changes handled during the port:

| 1.21.11 | 26.3 |
|---|---|
| `Bukkit#getPotionBrewer().addPotionMix(PotionMix)` / `removePotionMix` | `Bukkit#addRecipe(BrewingRecipe)` / `Bukkit#removeRecipe(NamespacedKey)` — `PotionMix`/`PotionBrewer` are deprecated for removal, Mojang moved brewing to data-driven recipes |
| `PotionMix.createPredicateChoice(predicate)` | `RecipeChoice.predicateChoice(predicate, displayStack)` |
| `ItemFlag.HIDE_ADDITIONAL_TOOLTIP` | `tooltip_display` data component (`TooltipDisplay.hiddenComponents(...)`) — the flag no longer exists in the game |
| `Entity#isInvulnerable()` (god mode toggle) | `Entity#isMarkedInvulnerable()`, i.e. the state set by `setInvulnerable` |
| `JavaPlugin#getDescription()` | `JavaPlugin#getPluginMeta()` |
| `ChatColor#translateAlternateColorCodes` | Adventure `LegacyComponentSerializer` (`&` → `§` codes) |

## Development

Run a local Paper test server with:

```bash
./gradlew runServer
```

`runServer` downloads Paper 26.3 into `run/`; the first start stops until you accept the
EULA in `run/eula.txt`.

Build the plugin with:

```bash
./gradlew build
```

## Status

AurionGo is still growing, but the current base is already usable for a real server. The codebase is organized in modules, so adding new systems later should stay manageable. The warn module is the next milestone — warn storage and escalation rules are coming.
