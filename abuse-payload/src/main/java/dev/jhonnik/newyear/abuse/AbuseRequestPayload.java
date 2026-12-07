package dev.jhonnik.newyear.abuse;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.UUID;

/**
 * Realm to abuse service request.
 *
 * <p>The service sends the request back with the {@link AbuseResponse} filled in.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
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
    private AbuseResponse response;
    /** Epoch millis when the current blocking phase is expected to end, or zero if unknown. */
    private long blockedUntil;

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
        /** Admin roll: random abuse with the roulette animation. */
        ROLL,
        /** Uses a roulette item to start a random abuse immediately. */
        ACTIVATE
    }

}
