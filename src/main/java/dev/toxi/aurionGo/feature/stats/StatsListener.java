package dev.toxi.aurionGo.feature.stats;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class StatsListener implements Listener {

    private final PlayerStatsService service;

    public StatsListener(PlayerStatsService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        this.service.handleJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        this.service.handleQuit(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        this.service.handleMove(
            event.getPlayer(),
            event.getFrom(),
            event.getTo()
        );
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onEntityDeath(EntityDeathEvent event) {
        Player killer = event.getEntity().getKiller();

        if (event.getEntity() instanceof Player victim) {
            this.service.recordDeath(victim);

            if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
                this.service.recordKill(killer);
            }

            return;
        }

        if (killer != null) {
            this.service.recordMobKill(killer);
        }
    }
}
