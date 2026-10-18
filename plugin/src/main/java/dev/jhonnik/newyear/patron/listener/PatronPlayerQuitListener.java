package dev.jhonnik.newyear.patron.listener;

import dev.jhonnik.newyear.patron.PatronService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public final class PatronPlayerQuitListener implements Listener {

    private final PatronService patronService;

    public PatronPlayerQuitListener(PatronService patronService) {
        this.patronService = patronService;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        patronService.destroy(event.getPlayer().getUniqueId());
    }
}