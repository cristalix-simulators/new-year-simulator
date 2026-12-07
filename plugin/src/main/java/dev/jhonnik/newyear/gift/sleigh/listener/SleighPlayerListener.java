package dev.jhonnik.newyear.gift.sleigh.listener;

import dev.jhonnik.newyear.gift.sleigh.SleighService;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.message.event.ModLoadedEvent;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public final class SleighPlayerListener implements Listener {

    private final SleighService service;

    public SleighPlayerListener(SleighService service) {
        this.service = service;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onModLoaded(ModLoadedEvent event) {
        NewYearPlayer player = event.getPlayer().getBungeePlayer();
        if (player != null) {
            service.restoreFlight(player);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!service.isFlying(event.getPlayer().getUniqueId()) || event.getTo() == null) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getWorld().equals(to.getWorld()) && from.distanceSquared(to) > 0) {
            Location location = from.clone();
            location.setYaw(to.getYaw());
            location.setPitch(to.getPitch());
            event.setTo(location);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        service.hideFlyingPlayersFrom(event.getPlayer());
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent event) {
        service.hideFlyingPlayersFrom(event.getPlayer());
    }
}
