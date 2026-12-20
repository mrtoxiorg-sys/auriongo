package dev.toxi.aurionGo.feature.size;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class SizeListener implements Listener {

    private final SizeService service;

    public SizeListener(SizeService service) {
        this.service = service;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        this.service.finishTransition(event.getPlayer());
    }
}
