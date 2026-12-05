package dev.jhonnik.newyear.abuse.arena;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * What a player earned in an arena game.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ArenaOutcome {

    /**
     * 1 is the winner, 0 means no place.
     */
    private int place;
    /**
     * Whether the player gets the reward for taking part.
     */
    private boolean participation;

}
