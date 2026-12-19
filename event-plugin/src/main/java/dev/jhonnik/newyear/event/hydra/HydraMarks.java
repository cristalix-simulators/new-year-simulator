package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;

import java.util.UUID;

/**
 * Places of things as marks of the map of the fight.
 */
final class HydraMarks {

    private HydraMarks() {
    }

    static FrostHydraPayload.Mark of(String kind, Location at) {
        return of(kind, at, null);
    }

    static FrostHydraPayload.Mark of(String kind, Location at, UUID playerId) {
        return new FrostHydraPayload.Mark(kind, Math.round(at.getX() * 10) / 10.0, Math.round(at.getZ() * 10) / 10.0,
                playerId);
    }

}
