package dev.jhonnik.newyear.abuse.arena;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.List;
import java.util.UUID;

/**
 * A game server claims the pending rewards of a player. The service marks what it returns with {@link #claimId} and
 * removes it only when the server confirms it with an {@link ArenaRewardsAckPayload}. A claim that is never
 * confirmed is released after a while.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Data
public class ArenaRewardsPayload extends CorePackage {

    private UUID playerId;
    private String claimId;
    private List<Placement> placements;

    public ArenaRewardsPayload(UUID playerId) {
        this.playerId = playerId;
    }

    @NoArgsConstructor
    @lombok.AllArgsConstructor
    @Data
    public static class Placement {

        private String eventId;
        private ArenaOutcome outcome;
        /**
         * A roulette item to give back, there is no event and no outcome then.
         */
        private boolean rouletteRefund;

    }

}
