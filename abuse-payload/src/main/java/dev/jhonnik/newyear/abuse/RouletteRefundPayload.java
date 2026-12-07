package dev.jhonnik.newyear.abuse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.UUID;

/**
 * A game server has a roulette item to give back to a player who is gone. The abuse service keeps it with the pending
 * rewards until a game server claims it.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class RouletteRefundPayload extends CorePackage {

    private UUID playerId;

}
