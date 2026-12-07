package dev.jhonnik.newyear.event.arena;

import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;

/**
 * What the arena needs from the game that runs on it. The arena waits for the players, shows them the briefing and
 * counts down; the game prepares them for it and starts when the arena says so.
 */
public interface ArenaGame {

    /**
     * Where arriving players appear.
     */
    Location getSpawnLocation();

    /**
     * Where a player who arrived after the start watches from.
     */
    Location getSpectatorLocation();

    /**
     * How long to wait for players who are still on their way.
     */
    Duration getArrivalTimeout();

    /**
     * How long the players have to read the briefing.
     */
    Duration getBriefingDuration();

    /**
     * How long the countdown before the start lasts, after the briefing is closed.
     */
    Duration getLaunchDuration();

    /**
     * How the game is played, for the briefing and the controls on the screen.
     */
    ArenaPayload.Guide getGuide();

    /**
     * Puts the players on their places. Nothing happens yet, the briefing is open.
     */
    void prepare(List<Player> players);

    /**
     * The countdown is over.
     */
    void start();

    /**
     * What the player sees while the game runs, {@code null} when there is nothing to show any more.
     */
    ArenaPayload.Hud getHud(Player player);

    /**
     * The client of a player became ready after the game was prepared, it has missed what was sent before.
     */
    default void onLateClient(Player player) {
    }

    void leave(Player player);

}
