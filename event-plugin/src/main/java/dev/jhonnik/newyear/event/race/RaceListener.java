package dev.jhonnik.newyear.event.race;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class RaceListener implements Listener {

    private final SleighRaceService raceService;

    public RaceListener(SleighRaceService raceService) {
        this.raceService = raceService;
    }

    /**
     * Nobody moves by themselves: before the start they stand, during the race the sleigh is flown by the client and the
     * server carries the real player to it.
     */
    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (raceService.isParticipant(event.getPlayer())) {
            raceService.onMove(event);
        }
    }

}
