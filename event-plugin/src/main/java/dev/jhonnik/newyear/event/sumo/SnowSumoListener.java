package dev.jhonnik.newyear.event.sumo;

import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;

public class SnowSumoListener implements Listener {

    private final SnowSumoService sumoService;

    public SnowSumoListener(SnowSumoService sumoService) {
        this.sumoService = sumoService;
    }

    /**
     * Interactions of players may be cancelled by the server, which also stops a snowball from being thrown. Blocks
     * stay untouched, only the use of the item in the hand is allowed again. It runs last, so nothing can cancel it back.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onInteract(PlayerInteractEvent event) {
        if ((event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)
                && sumoService.canThrow(event.getPlayer())) {
            event.setUseItemInHand(Event.Result.ALLOW);
        }
    }

    @EventHandler
    public void onLaunch(ProjectileLaunchEvent event) {
        if (event.getEntity() instanceof Snowball snowball && snowball.getShooter() instanceof Player shooter) {
            sumoService.onThrow(shooter);
        }
    }

    @EventHandler
    public void onHit(ProjectileHitEvent event) {
        if (event.getEntity() instanceof Snowball snowball
                && snowball.getShooter() instanceof Player shooter
                && event.getHitEntity() instanceof Player target) {
            sumoService.onHit(snowball, shooter, target);
        }
    }

}
