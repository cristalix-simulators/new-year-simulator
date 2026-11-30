package dev.jhonnik.newyear.abuse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

/**
 * Broadcast from the abuse service to all realms on every state change.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AbuseStatePayload extends CorePackage {

    private AbuseSnapshot snapshot;

}
