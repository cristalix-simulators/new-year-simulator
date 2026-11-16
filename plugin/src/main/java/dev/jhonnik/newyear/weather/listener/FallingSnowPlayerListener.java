package dev.jhonnik.newyear.weather.listener;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.weather.FallingSnowService;
import gg.cristalix.wada.common.event.PlayerWadaLoaded;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class FallingSnowPlayerListener implements Listener {

    private final FallingSnowService fallingSnowService;

    public FallingSnowPlayerListener(FallingSnowService fallingSnowService) {
        this.fallingSnowService = fallingSnowService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWadaLoaded(PlayerWadaLoaded event) {
        NewYearPlayer player = event.getPlayer().getBungeePlayer();
        if (player != null) {
            fallingSnowService.refresh(player);
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        NewYearPlayer player = event.getPlayer().getBungeePlayer();
        if (player != null) {
            fallingSnowService.refresh(player);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        fallingSnowService.remove(event.getPlayer().getUniqueId());
    }
}
