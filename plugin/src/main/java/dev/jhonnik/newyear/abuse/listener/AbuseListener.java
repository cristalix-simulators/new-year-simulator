package dev.jhonnik.newyear.abuse.listener;

import dev.jhonnik.newyear.abuse.AbuseDisplayService;
import dev.matswuuu.message.event.ModLoadedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class AbuseListener implements Listener {

    private final AbuseDisplayService displayService;

    public AbuseListener(AbuseDisplayService displayService) {
        this.displayService = displayService;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        displayService.remove(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onModLoaded(ModLoadedEvent event) {
        displayService.clientReady(event.getPlayer());
    }

}
