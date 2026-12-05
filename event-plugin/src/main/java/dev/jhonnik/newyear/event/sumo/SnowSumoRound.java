package dev.jhonnik.newyear.event.sumo;

import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Who plays a round and how it goes: the players, who is still on the platform, the
 * order in which the others fell, the last snowball hits and the knockouts. No Bukkit, just the bookkeeping.
 */
public class SnowSumoRound {

    /**
     * The last snowball that hit a player, so a fall can be credited to who pushed them.
     */
    private record Hit(UUID shooter, long time) {
    }

    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> alive = new LinkedHashSet<>();
    private final List<UUID> eliminatedOrder = new ArrayList<>();
    private final Map<UUID, Hit> lastHits = new HashMap<>();
    private final Map<UUID, Integer> knockouts = new HashMap<>();

    /**
     * Until when each timed bonus of a player lasts, and when the dash of a player is ready.
     */
    private final Map<UUID, Map<SnowSumoBonus, Long>> bonusEnds = new HashMap<>();
    private final Map<UUID, Long> dashReadyAt = new HashMap<>();

    @Getter
    private int startPlayers;

    public void join(UUID playerId) {
        participants.add(playerId);
        alive.add(playerId);
    }

    public void start() {
        startPlayers = alive.size();
    }

    public boolean isParticipant(UUID playerId) {
        return participants.contains(playerId);
    }

    public boolean isAlive(UUID playerId) {
        return alive.contains(playerId);
    }

    public Set<UUID> getParticipants() {
        return Collections.unmodifiableSet(participants);
    }

    public Set<UUID> getAlive() {
        return Collections.unmodifiableSet(alive);
    }

    public int aliveCount() {
        return alive.size();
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
        participants.remove(playerId);
    }

    public void grant(UUID playerId, SnowSumoBonus bonus, long until) {
        bonusEnds.computeIfAbsent(playerId, id -> new HashMap<>()).put(bonus, until);
    }

    public boolean hasBonus(UUID playerId, SnowSumoBonus bonus, long now) {
        Map<SnowSumoBonus, Long> ends = bonusEnds.get(playerId);
        return ends != null && ends.getOrDefault(bonus, 0L) > now;
    }

    /**
     * Until when each timed bonus of each player lasts.
     */
    public Map<UUID, Map<SnowSumoBonus, Long>> getBonusEnds() {
        return Collections.unmodifiableMap(bonusEnds);
    }

    public long getDashReadyAt(UUID playerId) {
        return dashReadyAt.getOrDefault(playerId, 0L);
    }

    public void setDashReadyAt(UUID playerId, long time) {
        dashReadyAt.put(playerId, time);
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
        return participants.isEmpty();
    }

}
