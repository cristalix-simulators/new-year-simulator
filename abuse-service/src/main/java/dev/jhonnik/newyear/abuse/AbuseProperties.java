package dev.jhonnik.newyear.abuse;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Duration;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AbuseProperties {

    private String id;
    private AbuseType type = AbuseType.GLOBAL;

    /**
     * Arena of an arena abuse, the id of the arena in the snowSumo config of the game server.
     */
    private String eventId;

    /**
     * Fewest registered players, of all servers together, for an arena to be created.
     */
    private int minPlayers = 2;

    /**
     * Registration window of an arena abuse.
     */
    private Duration registration = Duration.ofSeconds(45);


    /**
     * Relative chance to be picked by the roulette.
     */
    private int weight = 1;
    private Duration duration = Duration.ofMinutes(10);

}
