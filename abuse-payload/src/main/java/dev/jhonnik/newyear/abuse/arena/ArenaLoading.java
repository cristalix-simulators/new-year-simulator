package dev.jhonnik.newyear.abuse.arena;

/**
 * The loading screen of the way to an arena. It opens on the game server when the registration closes, before the
 * players are moved, and the arena closes it when the mod of the player is ready.
 */
public final class ArenaLoading {

    /**
     * The picture in the middle of the screen, a link; empty for a screen without one.
     */
    public static final String ICON = "";
    public static final double CONNECTING = 35;
    public static final double READY = 100;
    public static final String CONNECTING_TEXT = "Подключение к ивенту";
    public static final String READY_TEXT = "Готово";

    private ArenaLoading() {
    }

}
