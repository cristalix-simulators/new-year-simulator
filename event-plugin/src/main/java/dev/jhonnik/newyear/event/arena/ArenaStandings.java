package dev.jhonnik.newyear.event.arena;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * The rows of the standings as one player sees them: the best ones and, when they are not among them, the player.
 */
public final class ArenaStandings {

    private ArenaStandings() {
    }

    /**
     * @param ranking all players from the first place
     * @param limit   how many rows fit
     * @param value   the number of a player in the game
     * @param out     whether a player is out of the game
     */
    public static List<ArenaPayload.Row> rows(List<UUID> ranking, UUID viewer, int limit, ArenaMessenger messenger,
                                              Function<UUID, String> value, Predicate<UUID> out) {
        int own = ranking.indexOf(viewer);
        int shown = Math.min(limit, ranking.size());
        List<ArenaPayload.Row> rows = new ArrayList<>(shown);
        for (int index = 0; index < shown; index++) {
            // The last row gives its place to the viewer who is further down.
            int taken = index == shown - 1 && own >= shown ? own : index;
            UUID id = ranking.get(taken);
            rows.add(new ArenaPayload.Row(taken + 1, messenger.displayName(id), value.apply(id), id.equals(viewer),
                    out.test(id)));
        }
        return rows;
    }

}
