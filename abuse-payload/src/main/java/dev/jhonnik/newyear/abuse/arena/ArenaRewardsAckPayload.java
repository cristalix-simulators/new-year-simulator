package dev.jhonnik.newyear.abuse.arena;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.UUID;

/**
 * The game server answers a claim of {@link ArenaRewardsPayload}: either the rewards are given and the service removes
 * them, or they could not be given and the service releases the claim.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ArenaRewardsAckPayload extends CorePackage {

    private UUID playerId;
    private String claimId;
    private boolean delivered;

}
