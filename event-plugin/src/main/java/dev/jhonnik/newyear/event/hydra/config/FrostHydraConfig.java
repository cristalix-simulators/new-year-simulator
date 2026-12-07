package dev.jhonnik.newyear.event.hydra.config;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.matswuuu.simulator.visual.display.model.EntityModelDisplay;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The fight against the frost hydra. The players fight the hydra with snowballs. Nobody dies: the attacks add
 * frostbite, a fully frozen player is an ice block for a while. Times inside the animations of the model are fixed in
 * the code of the attacks, the numbers of the balance are here. The registration and the rewards are in the same config
 * section, which the game servers read.
 */
@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FrostHydraConfig {

    /**
     * The arena abuse of the fight names this id as its {@code eventId}.
     */
    @NotBlank
    private String eventId = "frost-hydra";

    /**
     * How long the arena waits for players who are still on their way.
     */
    @NotNull
    private Duration arrivalTimeout = Duration.ofSeconds(20);

    /**
     * The arena map with the points below.
     */
    @Valid
    private FrostHydraWorldDefinition world;

    /**
     * Where the hydra stands, the yaw of the point is where it looks.
     */
    @NotBlank
    private String hydraPoint = "hydra-spawn";
    @NotBlank
    private String playerSpawnPoint = "spawn";
    @NotNull
    private List<String> lanternPoints = new ArrayList<>(List.of("hydra-lantern-1", "hydra-lantern-2", "hydra-lantern-3"));

    /**
     * The model that stands on every lantern point, with the animations idle (burning) and out.
     */
    @Valid
    @NotNull
    private EntityModelDisplay lanternModel = defaultLantern();

    private double spawnSpread = 1.5;

    /**
     * How long the players read the briefing before the fight.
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
     * Pause with the results before the players go back.
     */
    @NotNull
    private Duration endDuration = Duration.ofSeconds(10);

    /**
     * Radius of the arena around the hydra: lines of the attacks and waves end there and gifts fall inside it.
     */
    @Positive
    private double arenaRadius = 30;
    /**
     * A player this deep below the player spawn is put back on it.
     */
    @Positive
    private double fallDepth = 10;

    /**
     * The time to beat the hydra, counted from the end of its appearance.
     */
    @NotNull
    private Duration fightDuration = Duration.ofMinutes(6);
    /**
     * How long the hydra retreats after a defeat before the results.
     */
    @NotNull
    private Duration defeatDuration = Duration.ofSeconds(5);

    @Valid
    @NotNull
    private Boss boss = new Boss();
    @Valid
    @NotNull
    private Snowballs snowballs = new Snowballs();
    @Valid
    @NotNull
    private Frost frost = new Frost();
    @Valid
    @NotNull
    private Gifts gifts = new Gifts();
    @Valid
    @NotNull
    private Attacks attacks = new Attacks();
    @Valid
    @NotNull
    private Score score = new Score();
    @Valid
    @NotNull
    private Messages messages = new Messages();
    @Data
    public static class Boss {

        @Valid
        private EntityModelDisplay model;

        /**
         * The degrees added to the yaw of the hydra for its model to look that way.
         */
        private double modelYaw = 0;

        @Positive
        private double minHealth = 1400;
        @Positive
        private double healthPerPlayer = 350;

        /**
         * The hitbox of the hydra: a box twice the radius wide around the hydra point, big enough for the heads.
         */
        @Positive
        private double hitboxRadius = 7;
        @Positive
        private double hitboxHeight = 12;
        /**
         * Every head also has a small hitbox of its own, a cube twice this wide around its mouth. A snowball that
         * hits it does {@link #headDamageMultiplier} times the damage.
         */
        @Positive
        private double headHitboxRadius = 1.6;
        @Positive
        private double headDamageMultiplier = 2;

        /**
         * The mouths of the heads in blocks from the hydra point: to the left of the hydra, up and forward. They
         * depend on the scale of the model.
         */
        @Size(min = 3, max = 3)
        private List<Double> leftHead = new ArrayList<>(List.of(1.2, 6.3, 10.2));
        @Size(min = 3, max = 3)
        private List<Double> midHead = new ArrayList<>(List.of(0.0, 12.0, 7.0));
        @Size(min = 3, max = 3)
        private List<Double> rightHead = new ArrayList<>(List.of(-1.2, 4.0, 11.4));

        /**
         * The second phase starts at this part of the health, the third at the next one.
         */
        private double secondPhaseHealth = 0.65;
        private double thirdPhaseHealth = 0.3;
        /**
         * The pause between the attacks, by phase.
         */
        @NotNull
        private Duration firstPhasePause = Duration.ofMillis(2400);
        @NotNull
        private Duration secondPhasePause = Duration.ofSeconds(2);
        @NotNull
        private Duration thirdPhasePause = Duration.ofMillis(1600);
    }

    @Data
    public static class Snowballs {

        @Positive
        private int stack = 16;
        @PositiveOrZero
        private int cooldownTicks = 6;
        @Positive
        private double damage = 1;
        @Positive
        private double volleyDamage = 3;
        /**
         * Multipliers of the damage: while the hydra is stunned and while the elves shield it.
         */
        @Positive
        private double stunMultiplier = 2;
        @Positive
        private double shieldMultiplier = 0.5;
    }

    @Data
    public static class Frost {

        @Positive
        private double limit = 100;
        @PositiveOrZero
        private double decayPerSecond = 2;
        @PositiveOrZero
        private double lanternDecayPerSecond = 14;
        @Positive
        private double lanternRadius = 3;
        /**
         * A frozen player who is not helped stays an ice block this long.
         */
        @NotNull
        private Duration frozenDuration = Duration.ofSeconds(30);
        /**
         * Team mates set a frozen player free by sneaking this close for this long, two of them twice as fast.
         */
        @NotNull
        private Duration reviveDuration = Duration.ofSeconds(4);
        @Positive
        private double reviveRadius = 2.5;
        @PositiveOrZero
        private double thawedFrost = 40;
        @NotNull
        private Duration thawedImmunity = Duration.ofSeconds(3);
        /**
         * How long a lantern stays out after a meteor.
         */
        @NotNull
        private Duration lanternOutDuration = Duration.ofSeconds(20);
    }

    @Data
    public static class Gifts {

        /**
         * A gift falls for every such part of the health the hydra loses.
         */
        @Positive
        private double healthStep = 0.1;
        @PositiveOrZero
        private double minHydraDistance = 9;
        /**
         * Gifts also fall by themselves about this often, while fewer than {@link #maxActive} lie on the arena.
         */
        @NotNull
        private Duration interval = Duration.ofSeconds(20);
        @Positive
        private int maxActive = 3;
        @NotNull
        private Duration lifetime = Duration.ofSeconds(20);
        @NotNull
        private Duration buffDuration = Duration.ofSeconds(8);
        /**
         * The level of the speed of the sled buff, 1 is Speed II (+40%).
         */
        @PositiveOrZero
        private int sledAmplifier = 1;
        /**
         * How many times faster the frostbite goes away with the warmth buff.
         */
        @Positive
        private double warmthDecayMultiplier = 4;
        /**
         * The pause between two snowballs with the flurry buff.
         */
        @PositiveOrZero
        private int flurryCooldownTicks = 1;
        /**
         * The picture of every buff by its name, a texture of the resource pack. Without it the card of the buff shows
         * the first letter of its name.
         */
        @NotNull
        private Map<String, String> buffTextures = new HashMap<>();
    }

    @Data
    public static class Attacks {

        /**
         * For every attack, by its name (see HydraAttackType), the time between the hydra picking it and the start of
         * it: it roars and gathers snow, so the players can see what is coming. An attack that is not listed starts
         * at once.
         */
        @NotNull
        private Map<String, Duration> leadIn = new HashMap<>();

        @Valid
        private Strike snowball = new Strike(4.5, 55);
        private double snowballKnockback = 0.9;
        private double snowballLift = 0.4;
        @NotNull
        private Duration driftDuration = Duration.ofSeconds(6);
        @Positive
        private double driftRadius = 3;
        /**
         * Hits per player of the fight that interrupt the snowball, and how long it stuns.
         */
        @Positive
        private double snowballInterruptHits = 4;
        @NotNull
        private Duration snowballStun = Duration.ofSeconds(3);

        /**
         * The splash on everybody: a ball at every player and so many more for every phase.
         */
        @Valid
        private Strike splash = new Strike(3.5, 35);
        @PositiveOrZero
        private int splashScatter = 4;

        @Valid
        private Strike icicle = new Strike(2, 45);

        @Valid
        private Strike snowman = new Strike(3.5, 60);
        @Valid
        private Minion snowmanMinion = new Minion();
        @Positive
        private int snowmanLimit = 3;

        @Positive
        private double breathRadius = 14;
        @PositiveOrZero
        private double breathPull = 0.22;
        @Positive
        private double breathMouthRadius = 4;
        @PositiveOrZero
        private double breathFrostPerSecond = 40;

        @Valid
        private Strike icicleRain = new Strike(2, 30);

        @Valid
        private Minion elfMinion = new Minion();
        @Positive
        private int elfBase = 2;
        @Positive
        private int elfPlayersPer = 4;
        @Positive
        private int elfLimit = 8;
        @Positive
        private double elfKeepDistance = 6;
        @NotNull
        private Duration elfThrowInterval = Duration.ofSeconds(2);
        @PositiveOrZero
        private double elfShardFrost = 15;
        @NotNull
        private Duration elvesCooldown = Duration.ofSeconds(45);

        /**
         * The shockwave: size is the width of the ring that hits.
         */
        @Valid
        private Strike shockwave = new Strike(1.4, 40);
        @Positive
        private double shockwaveSpeed = 0.55;
        @PositiveOrZero
        private double shockwaveKnockback = 0.8;

        /**
         * An icicle falls on a player this often all the time, by phase.
         */
        @NotNull
        private Duration firstPhaseStorm = Duration.ofSeconds(5);
        @NotNull
        private Duration secondPhaseStorm = Duration.ofMillis(3500);
        @NotNull
        private Duration thirdPhaseStorm = Duration.ofSeconds(2);

        @Valid
        private Strike cross = new Strike(2.5, 60);
        @NotNull
        private Duration iceLineDuration = Duration.ofSeconds(6);
        @NotNull
        private Duration crossCooldown = Duration.ofSeconds(40);

        @Valid
        private Strike meteor = new Strike(4.5, 70);
        @NotNull
        private Duration meteorCooldown = Duration.ofSeconds(25);

        @Positive
        private double absoluteZeroInterruptHits = 7;
        @NotNull
        private Duration absoluteZeroStun = Duration.ofSeconds(6);
        @PositiveOrZero
        private int absoluteZeroGifts = 2;
        @NotNull
        private Duration absoluteZeroCooldown = Duration.ofSeconds(40);
    }

    /**
     * The area of an attack (a radius, or the width of a line) and the frostbite it adds.
     */
    @Data
    public static class Strike {

        @Positive
        private double size;
        @PositiveOrZero
        private double frost;

        public Strike() {
        }

        public Strike(double size, double frost) {
            this.size = size;
            this.frost = frost;
        }
    }

    @Data
    public static class Minion {

        @Valid
        private EntityModelDisplay model;
        @Positive
        private int hits = 10;
        /**
         * The cylinder around the model that snowballs hit.
         */
        @Positive
        private double hitRadius = 1.1;
        @Positive
        private double hitHeight = 2.3;
        /**
         * Blocks per tick.
         */
        @Positive
        private double speed = 0.15;
        /**
         * How far from the hydra it appears.
         */
        private double minSpawnDistance = 6;
        private double maxSpawnDistance = 9;
        /**
         * A snowman explodes this long after it appeared.
         */
        private Duration lifetime = Duration.ofSeconds(6);
    }

    @Data
    public static class Score {

        private int hydraHit = 1;
        private int revive = 25;
        private int minionKill = 10;
        private int interrupt = 25;
        /**
         * Points needed for the participation reward.
         */
        private int minimum = 50;
    }

    /**
     * i18n keys of the notifications.
     */
    @Data
    public static class Messages {

        private String spawnStart = "i18n.simulator.new_year.frost_hydra.spawn_start";
        private String vulnerable = "i18n.simulator.new_year.frost_hydra.vulnerable";
        private String awakened = "i18n.simulator.new_year.frost_hydra.awakened";
        private String secondPhase = "i18n.simulator.new_year.frost_hydra.phase_2";
        private String thirdPhase = "i18n.simulator.new_year.frost_hydra.phase_3";
        private String frostBreath = "i18n.simulator.new_year.frost_hydra.frost_breath";
        private String elves = "i18n.simulator.new_year.frost_hydra.elves";
        private String shieldDown = "i18n.simulator.new_year.frost_hydra.shield_down";
        private String absoluteZero = "i18n.simulator.new_year.frost_hydra.absolute_zero";
        private String interrupted = "i18n.simulator.new_year.frost_hydra.interrupted";
        private String lanternOut = "i18n.simulator.new_year.frost_hydra.lantern_out";
        private String frozen = "i18n.simulator.new_year.frost_hydra.frozen";
        /**
         * To the others, gets the name of the frozen player.
         */
        private String teammateFrozen = "i18n.simulator.new_year.frost_hydra.teammate_frozen";
        private String shockwave = "i18n.simulator.new_year.frost_hydra.shockwave";
        private String victory = "i18n.simulator.new_year.frost_hydra.victory";
        private String defeat = "i18n.simulator.new_year.frost_hydra.defeat";
    }

    private static EntityModelDisplay defaultLantern() {
        EntityModelDisplay model = new EntityModelDisplay();
        model.setPath("bedrock/decorations/hydra_lantern.model");
        model.setAnimation("idle");
        return model;
    }

}
