package dev.jhonnik.newyear.abuse.arena;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What the players of an arena game earned. The abuse service keeps it until a game server claims it and tells all
 * servers about the winners.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ArenaResultPayload extends CorePackage {

    private String eventId;
    /**
     * Player id to what the player earned.
     */
    private Map<UUID, ArenaOutcome> outcomes;
    /**
     * Formatted nicknames of the winners.
     */
    private List<String> winners;

}
