package dev.jhonnik.newyear.abuse.arena;

/**
 * What the abuse service and the arena realm agree on.
 */
public final class ArenaRealm {

    private ArenaRealm() {
    }

    /**
     * The multiarena name of the arena games. It is own to this simulator, the name of the core events is shared by
     * every simulator that uses them.
     */
    public static String arenaName(String profile) {
        return "mtsw-new-year-event-" + profile;
    }

}
