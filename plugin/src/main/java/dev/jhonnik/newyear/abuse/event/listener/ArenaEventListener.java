package dev.jhonnik.newyear.abuse.event.listener;

import dev.jhonnik.newyear.abuse.event.ArenaEventService;
import dev.matswuuu.message.event.ModLoadedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class ArenaEventListener implements Listener {

    private final ArenaEventService eventService;

    public ArenaEventListener(ArenaEventService eventService) {
        this.eventService = eventService;
    }

    /**
     * Rewards are claimed once the client is ready, so their notifications are seen.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onModLoaded(ModLoadedEvent event) {
        eventService.claimRewards(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        eventService.leave(event.getPlayer());
    }

}
