package dev.jhonnik.newyear.abuse.event.sumo;

import dev.matswuuu.simulator.reward.config.Reward;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Snowball sumo arena on the game server. Players register through an arena abuse, are taken to the arena map,
 * the platform shrinks and snowballs push players away, the last one standing wins.
 * Nothing happens unless {@link #enabled} is set.
 */
@Data
public class SnowSumoConfig {

    private boolean enabled = false;

    /**
     * The arena abuse that opens the registration names this id as its {@code eventId}.
     */
    @NotBlank
    private String arenaId = "snow-sumo";

    /**
     * The arena map. Needs the point named by {@link #centerPoint}: the middle of the platform, where a player
     * stands on it (the platform blocks are right below this Y). The point named by {@link #spawnPoint} is optional.
     */
    @Valid
    private SnowSumoWorldDefinition world;

    /**
     * Where everybody waits for the start. Optional: without such a point on the map the center is used.
     */
    @NotBlank
    private String spawnPoint = "sumo-spawn";

    /**
     * Players are spread by up to this many blocks around the spawn so they do not stand in one spot.
     */
    private double spawnSpread = 1.5;

    @NotBlank
    private String centerPoint = "sumo-center";

    private int minPlayers = 2;

    /**
     * Wait after the players are taken to the arena. They can move but have no snowballs yet.
     */
    @NotNull
    private Duration prepareDuration = Duration.ofSeconds(5);

    /**
     * The round also ends earlier when one player is left.
     */
    @NotNull
    private Duration gameDuration = Duration.ofMinutes(5);

    /**
     * Pause with the result before the players go back.
     */
    @NotNull
    private Duration endDuration = Duration.ofSeconds(5);

    /**
     * Radius of the platform in blocks, counted from the center point. It must match the map. {@code 0} measures
     * it from the map at the start of every round: it walks away from the center along the platform until the
     * blocks end. The platform stops shrinking at {@link #minRadius}.
     */
    @PositiveOrZero
    private double radius = 0;
    @Positive
    private double minRadius = 3;
    @Positive
    private double shrinkStep = 2;
    @NotNull
    private Duration shrinkInterval = Duration.ofSeconds(15);
    @NotNull
    private Duration shrinkWarning = Duration.ofSeconds(5);

    /**
     * Thickness of the platform in blocks below the standing level, and blocks above it that are removed too
     * (walls, decorations). Everything in this range is removed on a shrink.
     */
    private int platformDepth = 2;
    private int platformHeight = 0;

    /**
     * A player this deep below the platform is out.
     */
    @Positive
    private double fallDepth = 6;

    /**
     * Snowball knockback: strength along the flight of the snowball and the upward push.
     */
    @Positive
    private double knockbackHorizontal = 1.6;
    private double knockbackVertical = 0.45;

    /**
     * Snowballs every player always has.
     */
    @Positive
    private int snowballs = 16;
    private int throwCooldownTicks = 6;

    /**
     * Height above the center where eliminated players watch from.
     */
    private double spectatorHeight = 8;

    /**
     * The round ends when one player is left, but only if at least this many played.
     */
    private int minPlayersToEnd = 2;

    /**
     * Rewards by place, 1 is the winner.
     */
    private Map<Integer, List<@Valid Reward>> rewards = new HashMap<>();

    /**
     * A fall is credited to the player whose snowball hit the faller within this time.
     */
    @NotNull
    private Duration lastHitWindow = Duration.ofSeconds(8);

    /**
     * i18n keys. Shrink messages get the radius, eliminated and winner get the full nickname, eliminatedBy gets
     * the nickname of who pushed and of who fell.
     */
    private String closedMessage = "";
    private String unavailableMessage = "";
    private String notEnoughPlayersMessage = "";
    private String shrinkWarningMessage = "";
    private String shrinkMessage = "";
    private String eliminatedMessage = "";
    private String eliminatedByMessage = "";
    private String winnerMessage = "";

    /**
     * The results after a round: a header, a line for each of the best three (place, nickname, knockouts) and, for
     * a player who is not among them, their own place. They stay this long on the screen.
     */
    private String resultsHeaderMessage = "";
    private String resultsPlaceMessage = "";
    private String resultsYouMessage = "";
    @NotNull
    private Duration resultsDuration = Duration.ofSeconds(10);

}
