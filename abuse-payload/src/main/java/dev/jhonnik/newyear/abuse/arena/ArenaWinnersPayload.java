package dev.jhonnik.newyear.abuse.arena;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.List;

/**
 * Broadcast from the abuse service to all game servers when an arena game has winners.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class ArenaWinnersPayload extends CorePackage {

    private String eventId;
    private List<String> winners;

}
