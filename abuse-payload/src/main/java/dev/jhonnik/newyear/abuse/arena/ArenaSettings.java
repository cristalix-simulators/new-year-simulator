package dev.jhonnik.newyear.abuse.arena;

/**
 * Names of the settings of an arena, written by the abuse service and read by the arena realm.
 */
public final class ArenaSettings {

    public static final String EVENT_ID = "eventId";
    /**
     * Player id to the name of the realm the player came from and goes back to.
     */
    public static final String BACK_REALMS = "backRealms";

    /**
     * The players who chose not to see other players.
     */
    public static final String HIDING_PLAYERS = "hidingPlayers";

    private ArenaSettings() {
    }

}
