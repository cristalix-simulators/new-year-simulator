package dev.jhonnik.newyear.abuse;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Service side of {@code newYear.abuse}: schedule rules only, display settings are read by realms.
 * The service idles unless {@link #enabled} is set.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class AbuseConfig {

    private boolean enabled = false;

    /**
     * Pause after any abuse ends before the next one may start.
     */
    private Duration cooldown = Duration.ofMinutes(30);

    /**
     * Length of the roulette animation, the rolled abuse starts when it is over.
     * Zero starts it at once.
     */
    private Duration rollDuration = Duration.ofSeconds(6);

    /**
     * Arena abuses: how long after the registration closes to wait for the first arena to start
     * before giving up and ending the abuse.
     */
    private Duration arenaStartGrace = Duration.ofMinutes(1);

    /**
     * Arena abuses: safety limit after the registration closes, the abuse ends even if an arena
     * never reports its end.
     */
    private Duration arenaMaxDuration = Duration.ofMinutes(30);

    /**
     * Arena abuses: how long to gather the registered players of the other servers after the first list arrived.
     */
    private Duration arenaGatherDuration = Duration.ofSeconds(5);

    private List<AbuseProperties> abuses = new ArrayList<>();

    public Optional<AbuseProperties> findArena(String eventId) {
        return abuses.stream()
                .filter(abuse -> abuse.getType() == AbuseType.ARENA && eventId.equals(abuse.getEventId()))
                .findFirst();
    }

    public Optional<AbuseProperties> find(String id) {
        return abuses.stream().filter(abuse -> abuse.getId().equals(id)).findFirst();
    }

}
