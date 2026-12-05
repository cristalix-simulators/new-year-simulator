package dev.jhonnik.newyear.event.race.config;

import dev.jhonnik.newyear.event.race.RaceShape;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * The sleigh race. The platform disappears when the countdown ends, everybody flies through the same rings and the
 * first one to collect {@link #targetScore} points wins. The rings are generated again for every race. The
 * registration and the rewards are in the same config section, which the game servers read.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class RaceConfig {

    /**
     * The arena abuse of the race names this id as its {@code eventId}.
     */
    @NotBlank
    private String eventId = "sleigh-race";

    /**
     * How long the arena waits for players who are still on their way.
     */
    @NotNull
    private Duration arrivalTimeout = Duration.ofSeconds(20);

    /**
     * The arena map. It needs the zone {@link #arenaZone} (the box the sleighs fly in), the point
     * {@link #spawnPoint} (the middle of the start grid, on the platform) and the zone {@link #startZone}
     * (a polygon around the platform). It must be open space: there is nothing to fly around.
     */
    @Valid
    private RaceWorldDefinition world;

    @NotBlank
    private String spawnPoint = "spawn";
    /**
     * The flight area: a box, and the rings of every race are made to fit in it. A sleigh does not go past it, and it crashes into the blocks inside it.
     */
    @NotBlank
    private String arenaZone = "race-arena";
    /**
     * Every block inside this zone is removed when the countdown ends and put back after the race.
     */
    @NotBlank
    private String startZone = "race-start";

    /**
     * Players stand on the start platform in rows of this many, this far from each other.
     */
    @Positive
    private int spawnColumns = 4;
    @Positive
    private double spawnSpacing = 3;

    /**
     * How long the players read the briefing on the platform before the start. Nobody can move.
     */
    @NotNull
    private Duration prepareDuration = Duration.ofSeconds(15);
    /**
     * The race ends when this time is over even if nobody collected enough points, the best score wins.
     */
    @NotNull
    private Duration gameDuration = Duration.ofMinutes(4);
    /**
     * Pause with the result before the players go back.
     */
    @NotNull
    private Duration endDuration = Duration.ofSeconds(10);

    /**
     * Points the first player to get them wins with.
     */
    @Positive
    private int targetScore = 30;

    // ---------------------------------------------------------------- the rings

    /**
     * The first ring is this far from the start, in blocks. The rings between the start and the loop are a smooth curve
     * onto the loop, {@link #ringCount} is the number of rings on the loop itself.
     */
    @DecimalMin("0")
    private double spawnClearance = 40;
    /**
     * Rings on the loop. They never disappear, every pass counts.
     */
    @Min(4)
    private int ringCount = 14;
    /**
     * The shapes of the loop. A race takes one of them at random. Without any, the loop is an ellipse.
     */
    @NotNull
    private List<RaceShape> shapes = new ArrayList<>(List.of(RaceShape.values()));
    /**
     * The loop fits in the middle of the arena zone, this many blocks short of its walls. It stays at the
     * middle height and goes up and down by up to {@link #heightWave} blocks along the way.
     */
    @DecimalMin("0")
    private double loopMargin = 8;
    private double heightWave = 7;
    /**
     * Radius of a ring at the start of the loop, it gets down to {@link #minRingRadius} at the end of it.
     */
    @DecimalMin("1")
    private double ringRadius = 4.5;
    @DecimalMin("1")
    private double minRingRadius = 3;
    /**
     * After this many rings in a row flown through in order (nothing skipped), the next ring of the player is gold: it
     * is worth {@link #goldPoints}. The streak goes on after it, and a ring flown through out of order ends it.
     * 0 means no gold rings.
     */
    @Min(0)
    private int goldStreak = 5;
    @Positive
    private int ringPoints = 1;
    @Positive
    private int goldPoints = 3;
    /**
     * A player cannot get the same ring again for this long, so one ring cannot be farmed by circling around it.
     */
    @NotNull
    private Duration passCooldown = Duration.ofSeconds(8);

    // ---------------------------------------------------------------- the flight

    /**
     * The sleigh is flown with the keys: A and D turn it, W and S make it faster or slower, space climbs and shift dives.
     * Speeds are in blocks per second, turn rates in degrees per second. The flight is the same for everybody: stats and
     * upgrades of the players do not count here.
     */
    @Positive
    private double cruiseSpeed = 16;
    /**
     * A boost starts at this speed and dies down to the cruise speed over {@link #boostSeconds}.
     */
    @Positive
    private double boostSpeed = 34;
    @Positive
    private double boostSeconds = 1.4;
    @Positive
    private double turnRate = 100;
    /**
     * During the boost the sleigh turns this much of the normal rate: it is faster but harder to steer.
     */
    @DecimalMin("0.05")
    private double boostTurnFactor = 0.45;
    @Positive
    private double maxPitch = 40;
    /**
     * What the server accepts from the client: a report that moves the sleigh faster than the boost speed times this
     * is shortened.
     */
    @DecimalMin("1")
    private double speedTolerance = 1.8;
    /**
     * The boost can be used again this long after it was used, there is nothing to collect for it.
     */
    @Positive
    private double boostCooldownSeconds = 5;

    // ---------------------------------------------------------------- the camera

    /**
     * The camera of the race: this high above the sleigh and this far behind it, looking at a point
     * {@link #cameraFocus} above it. A higher focus makes the view flatter and shows more of the way ahead.
     */
    private double cameraHeight = 3.5;
    @Positive
    private double cameraDistance = 10;
    private double cameraFocus = 2.5;

    // ---------------------------------------------------------------- look

    /**
     * Models of a ring and of the ring that a player should fly through next, drawn by the client of the player: the
     * next ring takes the place of the ordinary one for them. The sleighs are the ones of the gift delivery.
     */
    @Valid
    private EntityModelDisplay ringModel;
    @Valid
    private EntityModelDisplay nextRingModel;
    /**
     * Shown instead of the next ring while it is gold.
     */
    @Valid
    private EntityModelDisplay goldRingModel;
    /**
     * How high the middle of the ring is above the origin of the ring model, in model units.
     */
    private double ringCenterPixels = 48;
    /**
     * Turn the models, in degrees: the way a model faces in its file decides how much it needs.
     */
    private double ringYawOffset = 0;

    /**
     * Sounds and particles: a burst when a ring is passed, a trail during the boost.
     */
    private boolean effects = true;



}
