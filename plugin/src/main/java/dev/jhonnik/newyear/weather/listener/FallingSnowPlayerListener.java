package dev.jhonnik.newyear.weather.listener;

import dev.jhonnik.newyear.weather.FallingSnowService;
import gg.cristalix.wada.common.event.PlayerWadaLoaded;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;

public final class FallingSnowPlayerListener implements Listener {

    private final FallingSnowService fallingSnowService;

    public FallingSnowPlayerListener(FallingSnowService fallingSnowService) {
        this.fallingSnowService = fallingSnowService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWadaLoaded(PlayerWadaLoaded event) {
        fallingSnowService.restart(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        fallingSnowService.restart(event.getPlayer().getUniqueId());
    }
}
