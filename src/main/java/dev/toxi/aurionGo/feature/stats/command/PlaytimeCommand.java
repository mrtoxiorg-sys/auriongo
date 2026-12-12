package dev.toxi.aurionGo.feature.stats.command;

import dev.toxi.aurionGo.feature.stats.PlayerStatsService;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

public final class PlaytimeCommand implements CommandExecutor, TabCompleter {

    private static final String PERMISSION = "auriongo.command.misc.playtime";
    private static final String OTHERS_PERMISSION = "auriongo.command.misc.stats.others";

    private final PlayerStatsService service;

    public PlaytimeCommand(PlayerStatsService service) {
        this.service = service;
    }

    @Override
    public boolean onCommand(
        CommandSender sender,
        Command command,
        String label,
        String[] args
    ) {
        if (!sender.hasPermission(PERMISSION)) {
            sender.sendMessage(this.service.renderNoPermission());
            return true;
        }

        if (args.length > 1) {
            this.service.sendUsage(sender, label);
            return true;
        }

        if (args.length == 0) {
            if (!(sender instanceof Player)) {
                sender.sendMessage(this.service.renderPlayerOnly());
                return true;
            }

            this.service.sendPlaytime(sender, null);
            return true;
        }

        if (!sender.hasPermission(OTHERS_PERMISSION)) {
            sender.sendMessage(this.service.renderNoPermission());
            return true;
        }

        this.service.sendPlaytime(sender, args[0]);
        return true;
    }

    @Override
    public List<String> onTabComplete(
        CommandSender sender,
        Command command,
        String alias,
        String[] args
    ) {
        if (args.length != 1 || !sender.hasPermission(OTHERS_PERMISSION)) {
            return List.of();
        }

        String partial = args[0].toLowerCase();
        return Bukkit.getOnlinePlayers()
            .stream()
            .map(Player::getName)
            .filter(name -> name.toLowerCase().startsWith(partial))
            .sorted(String.CASE_INSENSITIVE_ORDER)
            .toList();
    }
}
