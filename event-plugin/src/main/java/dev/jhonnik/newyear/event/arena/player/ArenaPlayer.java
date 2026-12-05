package dev.jhonnik.newyear.event.arena.player;

import dev.matswuuu.simulator.event.player.EventPlayer;

import java.util.UUID;

/**
 * A player of an arena game. Nothing of the simulator is loaded for them.
 */
public class ArenaPlayer extends EventPlayer {

    public ArenaPlayer(UUID id) {
        super(id);
    }

}
