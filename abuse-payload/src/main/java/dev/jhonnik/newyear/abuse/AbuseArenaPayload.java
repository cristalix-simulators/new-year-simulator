package dev.jhonnik.newyear.abuse;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

/**
 * Sent by a game server when an arena game starts and when it ends, so the abuse service
 * knows when an arena abuse is over.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@Data
public class AbuseArenaPayload extends CorePackage {

    private final String eventId;
    private final boolean started;

}
