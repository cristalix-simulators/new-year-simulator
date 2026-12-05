package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Who the hydra is after. It picks the player who hurt it the most lately and stands close more often than others, and
 * rarely the same one twice in a row.
 */
final class HydraAggro {

    private static final double HIT_THREAT = 1;
    /**
     * The part of the threat that is left after a tick: half of it is forgotten in about seven seconds.
     */
    private static final double MEMORY = 0.995;
    private static final double THREAT_WEIGHT = 3;
    private static final double CLOSE_WEIGHT = 1.5;
    private static final double REPEAT_WEIGHT = 0.2;

    private final FrostHydraFight fight;
    private final Map<UUID, Double> threat = new HashMap<>();
    private UUID victim;

    HydraAggro(FrostHydraFight fight) {
        this.fight = fight;
    }

    void tick() {
        threat.replaceAll((id, value) -> value * MEMORY);
    }

    void onHit(Fighter by) {
        threat.merge(by.getId(), HIT_THREAT, Double::sum);
    }

    /**
     * The player the hydra is after. Another one is picked when they left or froze, {@code null} when nobody is left.
     */
    Fighter victim() {
        for (Fighter fighter : fight.targets()) {
            if (fighter.getId().equals(victim)) {
                return fighter;
            }
        }
        return next();
    }

    /**
     * Picks whom to go after now.
     */
    Fighter next() {
        List<Fighter> targets = fight.targets();
        if (targets.isEmpty()) {
            victim = null;
            return null;
        }
        double[] weights = new double[targets.size()];
        double total = 0;
        for (int i = 0; i < weights.length; i++) {
            weights[i] = weight(targets.get(i), targets.size());
            total += weights[i];
        }
        double roll = ThreadLocalRandom.current().nextDouble(total);
        int picked = 0;
        while (picked < weights.length - 1 && roll >= weights[picked]) {
            roll -= weights[picked++];
        }
        mark(targets.get(picked));
        return targets.get(picked);
    }

    private double weight(Fighter fighter, int targets) {
        double strongest = threat.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double hurt = strongest > 0 ? threat.getOrDefault(fighter.getId(), 0.0) / strongest : 0;
        Location hydra = fight.arena().getHydra();
        double distance = FrostHydraMap.flatDistance(hydra, fighter.player().getLocation());
        double close = Math.max(0, 1 - distance / fight.config().getArenaRadius());
        double weight = 1 + hurt * THREAT_WEIGHT + close * CLOSE_WEIGHT;
        return targets > 1 && fighter.getId().equals(victim) ? weight * REPEAT_WEIGHT : weight;
    }

    /**
     * The hydra goes after this player from now on.
     */
    void mark(Fighter fighter) {
        victim = fighter.getId();
    }

}
