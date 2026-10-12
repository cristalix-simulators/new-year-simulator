package dev.jhonnik.newyear.friend.listener;

import dev.jhonnik.newyear.friend.FriendBoostDisplayService;
import dev.jhonnik.newyear.friend.FriendBoostService;
import dev.matswuuu.message.event.ModLoadedEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.UUID;

public final class FriendBoostListener implements Listener {

    private final FriendBoostService service;
    private final FriendBoostDisplayService displayService;

    public FriendBoostListener(FriendBoostService service, FriendBoostDisplayService displayService) {
        this.service = service;
        this.displayService = displayService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();

        displayService.remove(playerId);
        service.join(playerId);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID playerId = event.getPlayer().getUniqueId();

        displayService.remove(playerId);
        service.leave(playerId);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onModLoaded(ModLoadedEvent event) {
        displayService.clientReady(event.getPlayer());
    }
}