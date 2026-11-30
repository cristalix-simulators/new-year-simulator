package dev.jhonnik.newyear.abuse.event.sumo;

import dev.matswuuu.simulator.world.SimulatorWorld;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who plays a round and how it goes: the players and the world each came from, who is still on the platform, the
 * order in which the others fell, the last snowball hits and the knockouts. No Bukkit, just the bookkeeping.
 */
public class SnowSumoRound {

    /**
     * The last snowball that hit a player, so a fall can be credited to who pushed them.
     */
    private record Hit(UUID shooter, long time) {
    }

    /**
     * The players and the world each came from, they go back to the spawn of it. The world may be {@code null}.
     */
    private final Map<UUID, SimulatorWorld> origins = new HashMap<>();
    private final Set<UUID> alive = new LinkedHashSet<>();
    private final List<UUID> eliminatedOrder = new ArrayList<>();
    private final Map<UUID, Hit> lastHits = new HashMap<>();
    private final Map<UUID, Integer> knockouts = new HashMap<>();

    @Getter
    private int startPlayers;
    @Getter
    @Setter
    private double radius;

    public void join(UUID playerId, SimulatorWorld origin) {
        origins.put(playerId, origin);
        alive.add(playerId);
    }

    public void start() {
        startPlayers = alive.size();
    }

    public boolean isParticipant(UUID playerId) {
        return origins.containsKey(playerId);
    }

    public boolean isAlive(UUID playerId) {
        return alive.contains(playerId);
    }

    public Set<UUID> getParticipants() {
        return Collections.unmodifiableSet(origins.keySet());
    }

    public Set<UUID> getAlive() {
        return Collections.unmodifiableSet(alive);
    }

    public int aliveCount() {
        return alive.size();
    }

    public SimulatorWorld getOrigin(UUID playerId) {
        return origins.get(playerId);
    }

    public void hit(UUID target, UUID shooter, long time) {
        lastHits.put(target, new Hit(shooter, time));
    }

    /**
     * Takes the player off the platform.
     *
     * @return who pushed them, when a snowball of that player hit them within the window, otherwise {@code null}
     */
    public UUID eliminate(UUID playerId, long now, long hitWindowMillis) {
        alive.remove(playerId);
        eliminatedOrder.add(playerId);

        Hit hit = lastHits.get(playerId);
        if (hit == null || now - hit.time() > hitWindowMillis) {
            return null;
        }
        knockouts.merge(hit.shooter(), 1, Integer::sum);
        return hit.shooter();
    }

    /**
     * A player who left: out of the round altogether.
     */
    public void leave(UUID playerId) {
        alive.remove(playerId);
        origins.remove(playerId);
    }

    public int knockouts(UUID playerId) {
        return knockouts.getOrDefault(playerId, 0);
    }

    /**
     * Places from the first: whoever is still on the platform, then the others, the last to fall first.
     */
    public List<UUID> ranking() {
        List<UUID> ranking = new ArrayList<>(alive);
        List<UUID> fallen = new ArrayList<>(eliminatedOrder);
        Collections.reverse(fallen);
        ranking.addAll(fallen);
        return ranking;
    }

    public boolean isEmpty() {
        return origins.isEmpty();
    }

}
