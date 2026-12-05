package dev.jhonnik.newyear.event.hydra;

import gg.cristalix.wada.component.particle.data.preset.WadaParticle;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ArmorStand;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * What the hydra and its minions throw: a block that really flies from the mouth to the place it hits, so it is seen
 * where it goes.
 */
final class HydraProjectiles {

    /**
     * The block on the head of an armor stand is this much above its feet.
     */
    private static final double HEAD_HEIGHT = 1.6;
    private static final int TRAIL_PERIOD = 2;

    private static final class Flight {

        private final ArmorStand stand;
        private final Location from;
        private final Location to;
        private final int ticks;
        private final double arc;
        private final Runnable impact;
        private int age;

        private Flight(ArmorStand stand, Location from, Location to, int ticks, double arc, Runnable impact) {
            this.stand = stand;
            this.from = from;
            this.to = to;
            this.ticks = ticks;
            this.arc = arc;
            this.impact = impact;
        }
    }

    private final FrostHydraFight fight;
    private final List<Flight> flights = new ArrayList<>();

    HydraProjectiles(FrostHydraFight fight) {
        this.fight = fight;
    }

    /**
     * @param arc    how high above the straight way the middle of the flight is
     * @param impact done when it arrives
     */
    void fly(Material block, Location from, Location to, int ticks, double arc, Runnable impact) {
        ArmorStand stand = HydraFx.marker(from.clone().add(0, -HEAD_HEIGHT, 0), block, false);
        flights.add(new Flight(stand, from.clone(), to.clone(), Math.max(1, ticks), arc, impact));
    }

    /**
     * Every tick.
     */
    void tick() {
        // An impact can throw something new or end the fight: walk over a copy.
        for (Flight flight : new ArrayList<>(flights)) {
            if (!flights.contains(flight)) {
                continue;
            }
            flight.age++;
            double part = Math.min(1, (double) flight.age / flight.ticks);
            Vector way = flight.to.toVector().subtract(flight.from.toVector());
            Location at = flight.from.clone().add(way.multiply(part))
                    .add(0, flight.arc * 4 * part * (1 - part), 0);
            flight.stand.teleport(at.clone().add(0, -HEAD_HEIGHT, 0));
            if (flight.age % TRAIL_PERIOD == 0) {
                fight.fx().burst(WadaParticle.FROST, at, 3, 0.4);
            }
            if (part >= 1) {
                flights.remove(flight);
                flight.stand.remove();
                flight.impact.run();
            }
        }
    }

    void clear() {
        flights.forEach(flight -> flight.stand.remove());
        flights.clear();
    }

}
