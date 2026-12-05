package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;

/**
 * Places of things as marks of the map of the fight.
 */
final class HydraMarks {

    private HydraMarks() {
    }

    static FrostHydraPayload.Mark of(String kind, Location at) {
        return new FrostHydraPayload.Mark(kind, Math.round(at.getX() * 10) / 10.0, Math.round(at.getZ() * 10) / 10.0);
    }

}
