package dev.jhonnik.newyear.event.sumo.config;

import dev.jhonnik.newyear.event.sumo.SnowSumoBonus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The snow sumo on the arena realm. The wall around the zone closes in and snowballs push players away, the last one standing wins.
 * The same config section holds the registration and the rewards, which the game servers read.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class SnowSumoConfig {

    /**
     * The event of the arena abuse that this game is.
     */
    @NotBlank
    private String eventId = "snow-sumo";

    /**
     * How long the arena waits for players who are still on their way.
     */
    @NotNull
    private Duration arrivalTimeout = Duration.ofSeconds(20);

    /**
     * The arena map, with its holes and buildings; the game does not change it. Needs the cube zone named by
     * {@link #zone} and the point named by {@link #spawnPoint}.
     */
    @Valid
    private SnowSumoWorldDefinition world;

    /**
     * Where everybody waits for the start. Its height is the standing level.
     */
    @NotBlank
    private String spawnPoint = "spawn";

    /**
     * Players are spread by up to this many blocks around the spawn so they do not stand in one spot.
     */
    private double spawnSpread = 1.5;

    /**
     * The play zone, a cube. The wall closes in from a square that covers it, and a player who goes below its bottom
     * is out.
     */
    @NotBlank
    private String zone = "sumo-zone";

    /**
     * How long the players read the briefing after they arrived.
     */
    @NotNull
    private Duration prepareDuration = Duration.ofSeconds(15);
    /**
     * The countdown before the start, after the briefing is closed: a bar at the top of the screen. The last seconds
     * are heard.
     */
    @NotNull
    private Duration launchDuration = Duration.ofSeconds(5);

    /**
     * The round also ends earlier when one player is left.
     */
    @NotNull
    private Duration gameDuration = Duration.ofMinutes(5);

    /**
     * Pause with the results before the players go back.
     */
    @NotNull
    private Duration endDuration = Duration.ofSeconds(10);

    /**
     * The wall is a square around the center of the zone. It starts at the side of the zone and closes in to
     * {@link #minRadius}, the distance in blocks from the center to its side.
     */
    @Positive
    private double minRadius = 3;
    /**
     * The wall starts to move this long after the start and gets to {@link #minRadius} after {@link #shrinkDuration}
     * more: fast at first, then slower and slower, by the power {@link #shrinkPower} (1 is even, the higher the more
     * it slows down). It moves evenly within every {@link #shrinkStep}, the clients get a new speed once per step.
     */
    @NotNull
    private Duration shrinkDelay = Duration.ofSeconds(15);
    @NotNull
    private Duration shrinkDuration = Duration.ofMinutes(3);
    @NotNull
    private Duration shrinkStep = Duration.ofSeconds(5);
    @DecimalMin("1")
    private double shrinkPower = 2;

    /**
     * Snowball knockback: strength along the flight of the snowball and the upward push.
     */
    @Positive
    private double knockbackHorizontal = 1.1;
    private double knockbackVertical = 0.35;

    /**
     * Snowballs every player always has.
     */
    @Positive
    private int snowballs = 16;
    private int throwCooldownTicks = 6;

    /**
     * A left click with a snowball: a quick push where the player looks, then it needs this long to be ready again.
     * The power is the speed of the push. Its upward part is multiplied by {@link #dashVerticalScale}, and a push from
     * the ground goes up at least with {@link #dashGroundLift}, so a dash carries about as far up as along the ground.
     */
    @NotNull
    private Duration dashCooldown = Duration.ofSeconds(6);
    @Positive
    private double dashPower = 0.85;
    @Positive
    private double dashVerticalScale = 0.95;
    @PositiveOrZero
    private double dashGroundLift = 0.35;

    /**
     * A bonus appears at a random place of the ground this often (the first one after {@link #bonusFirstDelay}),
     * as long as fewer than {@link #bonusMaxActive} lie there, and vanishes after {@link #bonusLifetime}. Without
     * kinds in {@link #bonuses} nothing appears.
     */
    @NotNull
    private Duration bonusInterval = Duration.ofSeconds(12);
    @NotNull
    private Duration bonusFirstDelay = Duration.ofSeconds(8);
    @Positive
    private int bonusMaxActive = 3;
    @NotNull
    private Duration bonusLifetime = Duration.ofSeconds(25);
    /**
     * How far from the center bonuses appear, as a part of the current radius of the wall. Closer places come up more
     * often.
     */
    @DecimalMin("0")
    @DecimalMax("1")
    private double bonusSpread = 0.6;
    /**
     * Bonuses lie on blocks at most this many blocks above or below the standing level, so they never end up high
     * up.
     */
    @PositiveOrZero
    private int bonusHeightReach = 5;
    @NotNull
    private List<SnowSumoBonus> bonuses = new ArrayList<>(List.of(SnowSumoBonus.values()));
    /**
     * How long the timed bonuses (power, speed, shield, barrage) last.
     */
    @NotNull
    private Duration bonusDuration = Duration.ofSeconds(10);
    /**
     * The textures of the bonus icons, above the head of a player who has the bonus and next to the hotbar of the
     * player. A kind without a texture is drawn as a colored square.
     */
    private Map<SnowSumoBonus, String> bonusTextures = new HashMap<>();
    /**
     * The knockback of the own snowballs with the power bonus, and of the snowballs that hit a player with the shield,
     * as a multiplier.
     */
    @Positive
    private double powerKnockbackMultiplier = 1.8;
    @Positive
    private double shieldKnockbackMultiplier = 0.35;
    /**
     * The level of the speed bonus, 0 is Speed I.
     */
    @PositiveOrZero
    private int speedAmplifier = 1;

    /**
     * Height above the center where eliminated players watch from.
     */
    private double spectatorHeight = 8;

    /**
     * The round ends when one player is left, but only if at least this many played.
     */
    private int minPlayersToEnd = 2;

    /**
     * A fall is credited to the player whose snowball hit the faller within this time.
     */
    @NotNull
    private Duration lastHitWindow = Duration.ofSeconds(8);

    /**
     * i18n keys. The shrink message is shown when the wall starts to move, eliminated gets the full nickname,
     * eliminatedBy the nickname of who pushed and of who fell.
     */
    private String shrinkMessage = "";
    private String eliminatedMessage = "";
    private String eliminatedByMessage = "";
    /**
     * Sent to everybody when a bonus appears, and to everybody in the round when a player takes one (by kind, it gets
     * the nickname of the player, no message when a kind is missing).
     */
    private String bonusSpawnedMessage = "";
    private Map<SnowSumoBonus, String> bonusMessages = new HashMap<>();

}
