package dev.jhonnik.newyear.gift.sleigh.listener;

import dev.jhonnik.newyear.gift.sleigh.SleighService;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

public final class SleighPlayerListener implements Listener {

    private final SleighService service;

    public SleighPlayerListener(SleighService service) {
        this.service = service;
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
    public void onQuit(PlayerQuitEvent event) {
        service.disconnect(event.getPlayer());
    }
}
