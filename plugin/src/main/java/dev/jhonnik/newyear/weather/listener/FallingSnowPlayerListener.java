package dev.jhonnik.newyear.weather.listener;

import dev.jhonnik.newyear.weather.FallingSnowService;
import gg.cristalix.wada.common.event.PlayerWadaLoaded;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

public final class FallingSnowPlayerListener implements Listener {

    private final FallingSnowService fallingSnowService;

    public FallingSnowPlayerListener(FallingSnowService fallingSnowService) {
        this.fallingSnowService = fallingSnowService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWadaLoaded(PlayerWadaLoaded event) {
        fallingSnowService.restart(event.getPlayer().getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        Location destination = event.getTo();
        if (destination != null && !event.getFrom().getWorld().equals(destination.getWorld())) {
            // Send the stop packet before the client switches worlds.
            fallingSnowService.restart(event.getPlayer().getUniqueId());
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        fallingSnowService.restart(event.getPlayer().getUniqueId());
    }
}
