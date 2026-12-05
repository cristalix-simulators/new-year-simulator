package dev.jhonnik.newyear.abuse.arena;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ru.cristalix.core.network.CorePackage;

import java.util.List;
import java.util.UUID;

/**
 * Sent by a game server when the registration for an arena event closes, with its registered players. The abuse
 * service collects the lists of all servers. It sends the message back only for players whose event does not happen,
 * with the reason in {@link #refusal}.
 */
@ToString(callSuper = true)
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@Data
public class ArenaPlayersPayload extends CorePackage {

    private String eventId;
    private List<UUID> players;
    /**
     * The players who chose not to see other players.
     */
    private List<UUID> hidingPlayers;
    /**
     * Players of one arena at most, 0 for no limit. More players are split into several arenas.
     */
    private int maxPlayers;
    private Refusal refusal;

    public ArenaPlayersPayload(String eventId, List<UUID> players, List<UUID> hidingPlayers, int maxPlayers) {
        this.eventId = eventId;
        this.players = players;
        this.hidingPlayers = hidingPlayers;
        this.maxPlayers = maxPlayers;
    }

    public ArenaPlayersPayload(String eventId, List<UUID> players, Refusal refusal) {
        this.eventId = eventId;
        this.players = players;
        this.refusal = refusal;
    }

    public enum Refusal {
        NOT_ENOUGH_PLAYERS,
        UNAVAILABLE
    }

}
