package dev.jhonnik.newyear.abuse;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.UUID;

/**
 * Realm to abuse service request.
 *
 * <p>Responses: {@code started}, {@code stopped}, {@code busy}, {@code cooldown},
 * {@code unknown}, {@code disabled}, {@code not-running}.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AbuseRequestPayload extends CorePackage {

    private Action action;
    /**
     * Abuse id for {@link Action#START}, ignored otherwise.
     */
    private String abuseId;
    /**
     * Ignore cooldown and replace a running abuse. Only for {@link Action#START}.
     */
    private boolean force;
    private UUID playerId;
    private String response;

    public AbuseRequestPayload(Action action, String abuseId, boolean force, UUID playerId) {
        this.action = action;
        this.abuseId = abuseId;
        this.force = force;
        this.playerId = playerId;
    }

    public enum Action {
        /** Admin start of a concrete abuse. */
        START,
        /** Admin stop of the running abuse, starts the cooldown. */
        STOP,
        /** Legacy purchase-time request. */
        ROULETTE,
        /** Admin roll: random abuse with the roulette animation, never queued. */
        ROLL,
        /** Uses a roulette item to start a random abuse immediately. */
        ACTIVATE
    }

}
