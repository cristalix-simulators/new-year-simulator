package dev.jhonnik.newyear.abuse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.List;
import java.util.UUID;

/**
 * Broadcast from the abuse service to all realms when a roulette spin rolls. The winner is already
 * decided, the abuse itself starts when the animation of {@code durationMillis} is over.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AbuseRollPayload extends CorePackage {

    /**
     * Abuses the roulette can land on.
     */
    private List<String> candidateIds;
    private String winnerId;
    /**
     * Who spun the roulette.
     */
    private UUID initiator;
    private long durationMillis;

}
