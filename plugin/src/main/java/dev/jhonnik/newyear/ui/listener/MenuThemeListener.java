package dev.jhonnik.newyear.ui.listener;

import dev.jhonnik.newyear.ui.MenuThemeSyncService;
import dev.matswuuu.message.event.ModLoadedEvent;
import gg.cristalix.wada.common.event.PlayerWadaLoaded;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

public final class MenuThemeListener implements Listener {

    private final MenuThemeSyncService service;

    public MenuThemeListener(MenuThemeSyncService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onModLoaded(ModLoadedEvent event) {
        service.send(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWadaLoaded(PlayerWadaLoaded event) {
        service.send(event.getPlayer());
    }
}
