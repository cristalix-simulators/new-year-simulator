package dev.jhonnik.newyear.event.race;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The bookkeeping of one race: who plays, where everybody is and how many points they have.
 */
final class RaceRound {

    /**
     * One player of the race.
     */
    @Getter
    @Setter
    static final class Racer {

        private final Map<Integer, Long> lastPass = new HashMap<>();
        private int score;
        /**
         * When the score last grew, the one who got there first wins a tie.
         */
        private long scoredAt;
        /**
         * Where the sleigh was at the last report, the feet of the rider. A pass of a ring is a move across it.
         */
        private double[] pos;
        private float yaw;
        private float pitch;
        private double speed;
        private boolean boosting;
        private long reportedAt;
        /**
         * When the next boost may be used, in milliseconds of the clock.
         */
        private long boostReadyAt;
        /**
         * Rings flown through in order in a row.
         */
        private int streak;
        /**
         * Whether the ring to fly through next is gold for the player.
         */
        private boolean goldNext;
        /**
         * The ring the player should fly through next, counting from 0.
         */
        private int nextRing;
    }

    private final Map<UUID, Racer> racers = new LinkedHashMap<>();
    @Getter
    private int startPlayers;

    void join(UUID id) {
        racers.put(id, new Racer());
        startPlayers = Math.max(startPlayers, racers.size());
    }

    void leave(UUID id) {
        racers.remove(id);
    }

    boolean isParticipant(UUID id) {
        return racers.containsKey(id);
    }

    boolean isEmpty() {
        return racers.isEmpty();
    }

    Racer get(UUID id) {
        return racers.get(id);
    }

    Set<UUID> getParticipants() {
        return racers.keySet();
    }

    Map<UUID, Racer> getRacers() {
        return racers;
    }

    /**
     * Places from the first: the most points, whoever got them earlier first.
     */
    List<UUID> ranking() {
        List<UUID> ids = new ArrayList<>(racers.keySet());
        ids.sort(Comparator
                .<UUID>comparingInt(id -> -racers.get(id).getScore())
                .thenComparingLong(id -> racers.get(id).getScoredAt()));
        return ids;
    }

    int score(UUID id) {
        Racer racer = racers.get(id);
        return racer == null ? 0 : racer.getScore();
    }

}
