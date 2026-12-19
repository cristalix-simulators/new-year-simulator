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

    /**
     * The final results are read at a glance: the first places and nothing else, but the player who is further down
     * still finds their own row.
     */
    public static final int PODIUM = 3;

    private ArenaStandings() {
    }

    /**
     * The standings during the game: as many rows as fit, the last one gives its place to the viewer who is further
     * down.
     *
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
            int taken = index == shown - 1 && own >= shown ? own : index;
            rows.add(row(ranking, taken, viewer, messenger, value, out));
        }
        return rows;
    }

    /**
     * The final results: the {@link #PODIUM} first places, and under them the viewer who is not among them.
     *
     * @param ranking all players from the first place
     * @param value   the number of a player in the game
     * @param out     whether a player is out of the game
     */
    public static List<ArenaPayload.Row> podium(List<UUID> ranking, UUID viewer, ArenaMessenger messenger,
                                                Function<UUID, String> value, Predicate<UUID> out) {
        int own = ranking.indexOf(viewer);
        int shown = Math.min(PODIUM, ranking.size());
        List<ArenaPayload.Row> rows = new ArrayList<>(shown + 1);
        for (int index = 0; index < shown; index++) {
            rows.add(row(ranking, index, viewer, messenger, value, out));
        }
        if (own >= shown) {
            rows.add(row(ranking, own, viewer, messenger, value, out));
        }
        return rows;
    }

    private static ArenaPayload.Row row(List<UUID> ranking, int index, UUID viewer, ArenaMessenger messenger,
                                        Function<UUID, String> value, Predicate<UUID> out) {
        UUID id = ranking.get(index);
        return new ArenaPayload.Row(index + 1, messenger.displayName(id), value.apply(id), id.equals(viewer),
                out.test(id));
    }

}
