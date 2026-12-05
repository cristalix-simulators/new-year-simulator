package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Follows the snowballs of the fight. The minions are only models for the game, and a hitbox as big as the one of the
 * hydra is not always found by the game, so the way of every snowball is checked against them here, each tick, along
 * the whole piece it flew.
 */
final class HydraSnowballs {

    private static final double CHECK_STEP = 0.4;

    private static final class Flight {

        private final UUID shooter;
        private Vector last;

        private Flight(UUID shooter, Vector last) {
            this.shooter = shooter;
            this.last = last;
        }
    }

    private final FrostHydraFight fight;
    private final Map<Snowball, Flight> flights = new HashMap<>();

    HydraSnowballs(FrostHydraFight fight) {
        this.fight = fight;
    }

    void track(Snowball snowball, Player shooter) {
        flights.put(snowball, new Flight(shooter.getUniqueId(), snowball.getLocation().toVector()));
    }

    /**
     * A snowball ran into something: the hydra, or else its last piece is checked.
     */
    void land(Snowball snowball, Entity hit) {
        Flight flight = flights.remove(snowball);
        if (flight == null) {
            return;
        }
        Fighter shooter = fight.fighter(flight.shooter);
        if (shooter == null) {
            return;
        }
        if (hit != null && fight.isHydra(hit)) {
            fight.damage(shooter);
        } else {
            strike(snowball, flight, shooter);
        }
    }

    /**
     * Every tick.
     */
    void tick() {
        // A hit can end the fight, which drops all snowballs: walk over a copy.
        for (Snowball snowball : new ArrayList<>(flights.keySet())) {
            Flight flight = flights.get(snowball);
            if (flight == null) {
                continue;
            }
            if (!snowball.isValid()) {
                flights.remove(snowball);
                continue;
            }
            Fighter shooter = fight.fighter(flight.shooter);
            if (shooter != null && strike(snowball, flight, shooter)) {
                flights.remove(snowball);
                snowball.remove();
            }
        }
    }

    private boolean strike(Snowball snowball, Flight flight, Fighter shooter) {
        Location now = snowball.getLocation();
        Vector from = flight.last;
        Vector way = now.toVector().subtract(from);
        flight.last = now.toVector();

        int steps = Math.max(1, (int) Math.ceil(way.length() / CHECK_STEP));
        List<HydraTarget> targets = fight.snowTargets();
        for (int step = 1; step <= steps; step++) {
            double part = (double) step / steps;
            double x = from.getX() + way.getX() * part;
            double y = from.getY() + way.getY() * part;
            double z = from.getZ() + way.getZ() * part;
            for (HydraTarget target : targets) {
                if (target.contains(x, y, z)) {
                    target.hit(shooter);
                    return true;
                }
            }
        }
        return false;
    }

    void clear() {
        flights.keySet().forEach(Snowball::remove);
        flights.clear();
    }

}
