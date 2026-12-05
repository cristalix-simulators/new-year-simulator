package dev.jhonnik.newyear.event.hydra;

/**
 * Something of the fight that snowballs hit. Players are not one: they are hit by the game itself.
 */
interface HydraTarget {

    boolean contains(double x, double y, double z);

    void hit(Fighter by);

}
