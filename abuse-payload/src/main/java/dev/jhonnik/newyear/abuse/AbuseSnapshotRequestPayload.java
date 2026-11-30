package dev.jhonnik.newyear.abuse;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

/**
 * Realm asks the service for the current state, e.g. after a restart.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Data
public class AbuseSnapshotRequestPayload extends CorePackage {

    private AbuseSnapshot snapshot;

}
