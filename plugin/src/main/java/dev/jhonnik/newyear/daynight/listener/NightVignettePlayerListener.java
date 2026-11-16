package dev.jhonnik.newyear.daynight.listener;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.daynight.DayNightService;
import dev.jhonnik.newyear.daynight.NightVignetteService;
import gg.cristalix.wada.common.event.PlayerWadaLoaded;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class NightVignettePlayerListener implements Listener {

    private final DayNightService dayNightService;
    private final NightVignetteService nightVignetteService;

    public NightVignettePlayerListener(DayNightService dayNightService, NightVignetteService nightVignetteService) {
        this.dayNightService = dayNightService;
        this.nightVignetteService = nightVignetteService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWadaLoaded(PlayerWadaLoaded event) {
        nightVignetteService.forget(event.getPlayer());
        NewYearPlayer player = event.getPlayer().getBungeePlayer();
        if (player == null || !Boolean.TRUE.equals(player.getModStates().get("wada"))) {
            return;
        }
        nightVignetteService.update(event.getPlayer(), dayNightService.getCurrentPhase());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        nightVignetteService.forget(event.getPlayer());
    }
}
