package dev.jhonnik.newyear.event.sumo;

/**
 * The bonuses that appear on the platform of the snow sumo. A player takes one by walking into it.
 */
public enum SnowSumoBonus {

    /**
     * The snowballs of the player push much harder for a while.
     */
    POWER(),
    /**
     * The player runs faster for a while.
     */
    SPEED(),
    /**
     * Snowballs that hit the player push them much less for a while.
     */
    SHIELD(),
    /**
     * The player throws snowballs without the pause between throws for a while.
     */
    BARRAGE();

}
