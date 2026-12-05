package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;

public class FrostHydraListener implements Listener {

    private final FrostHydraService hydraService;

    public FrostHydraListener(FrostHydraService hydraService) {
        this.hydraService = hydraService;
    }

    /**
     * Throwing a snowball is allowed even when the interaction is cancelled.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        if ((event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)
                && hydraService.canThrow(event.getPlayer())) {
            event.setUseItemInHand(Event.Result.ALLOW);
        }
    }

    @EventHandler
    public void onLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity() instanceof Snowball snowball && snowball.getShooter() instanceof Player shooter)
                || !hydraService.isParticipant(shooter)) {
            return;
        }
        if (hydraService.canThrow(shooter)) {
            hydraService.onThrow(snowball, shooter);
        } else {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof Snowball snowball) {
            hydraService.onLand(snowball, event.getHitEntity());
        }
    }

    /**
     * Nobody is hurt in the fight, and snowballs do not push players. The health of the hydra is counted by the fight.
     */
    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && hydraService.isParticipant(player)
                || hydraService.isHydra(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    /**
     * A frozen player can look around and fall, but not walk or jump.
     */
    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Location from = event.getFrom();
        Location to = event.getTo();
        if ((from.getX() != to.getX() || from.getZ() != to.getZ() || to.getY() > from.getY())
                && hydraService.isFrozen(event.getPlayer())) {
            Location held = from.clone();
            held.setYaw(to.getYaw());
            held.setPitch(to.getPitch());
            event.setTo(held);
        }
    }

}
