package dev.jhonnik.newyear.event.hydra;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * The messages of the frost hydra fight between the game server and the client.
 */
public final class FrostHydraPayload {

    /**
     * Server to client: the state of the player in the fight. It replaces what the client knew.
     */
    public static final String HUD = "sim:hydra-hud";

    /**
     * Server to client: the state of the hydra. The client draws its model, turned the way the server says, and the bar
     * of its health.
     */
    public static final String BOSS = "sim:hydra-boss";

    /**
     * Server to client: a zone of an attack on the floor appeared, changed or vanished. The client draws it, fills it up
     * until the hit, moves the ones that follow something and tells the player what to do.
     */
    public static final String ZONE = "sim:hydra-zone";

    /**
     * Server to client: where the things of the fight are, for the map, a couple of times a second.
     */
    public static final String RADAR = "sim:hydra-radar";

    public static final String MARK_LANTERN = "LANTERN";
    public static final String MARK_LANTERN_OUT = "LANTERN_OUT";
    public static final String MARK_GIFT = "GIFT";
    public static final String MARK_ELF = "ELF";
    public static final String MARK_SNOWMAN = "SNOWMAN";
    public static final String MARK_ALLY = "ALLY";
    public static final String MARK_ALLY_FROZEN = "ALLY_FROZEN";

    /**
     * Still aiming: the place moves, nothing hits yet.
     */
    public static final String ZONE_AIM = "AIM";
    /**
     * It hits: when {@link Zone#impactIn} is over, or all the time when that is 0.
     */
    public static final String ZONE_STRIKE = "STRIKE";
    /**
     * A ring that runs outward from the middle, to be jumped over.
     */
    public static final String ZONE_WAVE = "WAVE";
    /**
     * Whoever is outside all of these is hit when the time is over.
     */
    public static final String ZONE_SAFE = "SAFE";
    /**
     * Slows who walks in it.
     */
    public static final String ZONE_SLOW = "SLOW";
    /**
     * Pulls to its middle.
     */
    public static final String ZONE_PULL = "PULL";
    /**
     * The light of a burning lantern, it warms who stands in it.
     */
    public static final String ZONE_WARM = "WARM";

    private FrostHydraPayload() {
    }

    /**
     * A circle, or a line from one place to another.
     */
    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Zone {

        /**
         * A zone with the same id replaces the old one.
         */
        @SerializedName("id")
        private int id;
        @SerializedName("removed")
        private boolean removed;
        /**
         * One of the {@code ZONE_} constants.
         */
        @SerializedName("kind")
        private String kind;
        @SerializedName("line")
        private boolean line;
        /**
         * The middle of a circle or a wave, the start of a line.
         */
        @SerializedName("x")
        private double x;
        @SerializedName("y")
        private double y;
        @SerializedName("z")
        private double z;
        /**
         * The end of a line.
         */
        @SerializedName("toX")
        private double toX;
        @SerializedName("toZ")
        private double toZ;
        /**
         * The radius of a circle, the width of a line or of a wave.
         */
        @SerializedName("size")
        private double size;
        /**
         * How long until the hit and how long the zone stays, in milliseconds. A zone that stays 0 stays until it is
         * taken away.
         */
        @SerializedName("impactIn")
        private long impactIn;
        @SerializedName("lastsFor")
        private long lastsFor;
        /**
         * Whether a circle follows the entity {@link #entityId}.
         */
        @SerializedName("follows")
        private boolean follows;
        @SerializedName("entityId")
        private int entityId;
        /**
         * Whether the zone turns with the hydra: its place is {@link #headLeft} to the left of {@link #x}, {@link #z} and
         * {@link #headForward} in front. A line goes from there forward to the edge of the arena, {@link #reach} away
         * from the hydra.
         */
        @SerializedName("anchored")
        private boolean anchored;
        @SerializedName("headLeft")
        private double headLeft;
        @SerializedName("headForward")
        private double headForward;
        @SerializedName("reach")
        private double reach;
        /**
         * The radius of a wave at its start and how many blocks a second it grows.
         */
        @SerializedName("radius")
        private double radius;
        @SerializedName("speed")
        private double speed;
        /**
         * Whether a wall close to the player on the way to the source of the attack protects from it. The source of an
         * anchored zone is its own place.
         */
        @SerializedName("coverable")
        private boolean coverable;
        @SerializedName("sourceX")
        private double sourceX;
        @SerializedName("sourceZ")
        private double sourceZ;
        /**
         * How far from the player toward the source a wall is looked for.
         */
        @SerializedName("coverReach")
        private double coverReach;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Hud {

        /**
         * Whether the HUD is shown: the player is in a fight.
         */
        @SerializedName("active")
        private boolean active;
        /**
         * The frostbite of the player, 0 to {@link #frostLimit}.
         */
        @SerializedName("frost")
        private int frost;
        @SerializedName("frostLimit")
        private int frostLimit;
        /**
         * How long the player stays an ice block if nobody helps, in milliseconds, 0 when not frozen.
         */
        @SerializedName("frozenFor")
        private long frozenFor;
        /**
         * How far team mates got with setting the frozen player free, in percent.
         */
        @SerializedName("revive")
        private int revive;
        /**
         * The buffs the player has now.
         */
        @SerializedName("buffs")
        private List<Buff> buffs = new ArrayList<>();
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Boss {

        /**
         * Whether there is a hydra to show.
         */
        @SerializedName("active")
        private boolean active;
        /**
         * The model of the hydra with the animation it plays now.
         */
        @SerializedName("model")
        private ModelDisplay model;
        /**
         * Where the hydra stands: x, y and z.
         */
        @SerializedName("pos")
        private double[] pos;
        /**
         * The degrees added to the yaw for the model to look that way.
         */
        @SerializedName("modelYaw")
        private double modelYaw;
        /**
         * Where the hydra is turned, in degrees of the game.
         */
        @SerializedName("yaw")
        private int yaw;
        /**
         * The health left, 0 to 1.
         */
        @SerializedName("health")
        private double health;
        /**
         * The parts of the health at which the second and the third phase start.
         */
        @SerializedName("secondPhase")
        private double secondPhase;
        @SerializedName("thirdPhase")
        private double thirdPhase;
        /**
         * The phase of the hydra, from 1.
         */
        @SerializedName("phase")
        private int phase;
        /**
         * Whether the health bar is shown: the hydra can be hurt or is dying.
         */
        @SerializedName("bar")
        private boolean bar;
        @SerializedName("shielded")
        private boolean shielded;
        @SerializedName("stunned")
        private boolean stunned;
        /**
         * Hits that already went into breaking off the gathered attack, and how many it takes, 0 when there is nothing
         * to break off.
         */
        @SerializedName("interruptHits")
        private int interruptHits;
        @SerializedName("interruptNeed")
        private int interruptNeed;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Buff {

        /**
         * The name of the buff.
         */
        @SerializedName("buff")
        private String buff;
        /**
         * How long it still lasts, in milliseconds.
         */
        @SerializedName("endsIn")
        private long endsIn;
        /**
         * How long it lasts when it is new, in milliseconds.
         */
        @SerializedName("duration")
        private long duration;
        /**
         * The texture of the picture of the buff, empty for none.
         */
        @SerializedName("texture")
        private String texture;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Radar {

        /**
         * The radius of the arena and its middle, where the hydra stands.
         */
        @SerializedName("radius")
        private double radius;
        @SerializedName("x")
        private double x;
        @SerializedName("z")
        private double z;
        @SerializedName("marks")
        private List<Mark> marks = new ArrayList<>();
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Mark {

        /**
         * One of the {@code MARK_} constants.
         */
        @SerializedName("kind")
        private String kind;
        @SerializedName("x")
        private double x;
        @SerializedName("z")
        private double z;
        /**
         * The team mate the mark stands for, {@code null} for a thing.
         */
        @SerializedName("playerId")
        private UUID playerId;
    }

}
