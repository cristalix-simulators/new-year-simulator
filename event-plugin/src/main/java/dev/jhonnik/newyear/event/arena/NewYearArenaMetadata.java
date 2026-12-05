package dev.jhonnik.newyear.event.arena;

import dev.matswuuu.simulator.event.EventArenaMetadata;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The settings of an arena, see {@code ArenaSettings}.
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class NewYearArenaMetadata extends EventArenaMetadata {

    /**
     * Player id to the name of the realm the player goes back to.
     */
    private Map<UUID, String> backRealms = new HashMap<>();
    /**
     * The players who chose not to see other players.
     */
    private Set<UUID> hidingPlayers = new HashSet<>();

}
