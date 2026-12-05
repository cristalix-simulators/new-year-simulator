package dev.jhonnik.newyear.event.race;

import lombok.Value;

/**
 * A ring of a race: where it is, which way it looks and how far from its middle a pass still counts.
 */
@Value
class RaceRing {

    double[] pos;
    /**
     * The direction of the flight through the ring, a unit vector. A ring counts only when it is passed this way.
     */
    double[] normal;
    double radius;
}
