package dev.jhonnik.newyear.event.race;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Messages of the sleigh race. The sleigh of a player is flown by their client, so it is smooth, and the camera is
 * the one of the gift delivery. The server takes the reported positions, keeps the real player with the sleigh, decides
 * which rings were passed and draws the sleighs and the rings with entities.
 */
public final class RacePayload {

    /**
     * Server to client: a race is prepared. Carries the settings of the flight.
     */
    public static final String START = "sim:race-start";
    /**
     * Server to client: the phase of the race and the next ring of the receiver, a few times a second.
     */
    public static final String STATE = "sim:race-state";
    /**
     * Server to client: the race is over, the client puts the camera back and hides the HUD.
     */
    public static final String END = "sim:race-end";
    /**
     * Server to client: where the sleighs are, a few times a second. Seven numbers per racer that is in the race: the
     * index in {@link Start#getRacers()}, x, y, z, the heading, the pitch and the speed in blocks per second. The
     * clients move the sleighs on from the last position with that speed, so they do not wait for the next message.
     */
    public static final String POSITIONS = "sim:race-positions";
    /**
     * Client to server: where the sleigh is.
     */
    public static final String REPORT = "sim:race-report";

    /**
     * The sleighs wait for the start.
     */
    public static final String PHASE_PREPARED = "PREPARED";
    public static final String PHASE_RUNNING = "RUNNING";
    public static final String PHASE_ENDING = "ENDING";

    /**
     * Numbers per racer in {@link Positions#getData()}.
     */
    public static final int POSITION_STRIDE = 7;

    private RacePayload() {
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Start {

        /**
         * Who the receiver is, to find the own line among the scores.
         */
        @SerializedName("playerId")
        private String playerId;
        /**
         * Camera behind the sleigh: its height above it, its distance behind it and the height above the sleigh of the
         * point it looks at.
         */
        @SerializedName("cameraHeight")
        private double cameraHeight;
        @SerializedName("cameraSide")
        private double cameraSide;
        @SerializedName("cameraFocus")
        private double cameraFocus;
        /**
         * The sleigh of the receiver is drawn by their own client, so it never lags behind the rider and the camera; the
         * others are drawn by entities. The model, its turn and where the rider sits are the ones of the gift delivery.
         */
        @SerializedName("sleighModel")
        private ModelDisplay sleighModel;
        @SerializedName("modelYaw")
        private double modelYaw;
        @SerializedName("riderOffset")
        private double[] riderOffset;
        /**
         * Where this player starts: the feet of the rider and the heading in degrees.
         */
        @SerializedName("spawn")
        private double[] spawn;
        @SerializedName("spawnYaw")
        private double spawnYaw;
        @SerializedName("flight")
        private Flight flight;
        /**
         * Whether the receiver hides other players (the setting of the simulator). The other sleighs are hidden then too.
         */
        @SerializedName("hidePlayers")
        private boolean hidePlayers;
        /**
         * The rings are drawn by the client, so they are seen from anywhere and cost no entities. The next ring of the
         * player is drawn with {@code nextRingModel} instead of the ordinary one.
         */
        @SerializedName("ringModel")
        private ModelDisplay ringModel;
        @SerializedName("nextRingModel")
        private ModelDisplay nextRingModel;
        /**
         * Drawn instead of {@code nextRingModel} while the next ring of the player is gold.
         */
        @SerializedName("goldRingModel")
        private ModelDisplay goldRingModel;
        @SerializedName("rings")
        private List<Ring> rings = new ArrayList<>();
        /**
         * Everybody in the race, in the order that {@link Positions} counts by.
         */
        @SerializedName("racers")
        private List<PlayerState> racers = new ArrayList<>();
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Ring {

        /**
         * Where the origin of the ring model goes: the model stands on it, the middle of the ring is above.
         */
        @SerializedName("pos")
        private double[] pos;
        /**
         * Heading of the model in degrees.
         */
        @SerializedName("yaw")
        private double yaw;
        /**
         * The middle of the ring, and the direction of the flight through it (a unit vector).
         */
        @SerializedName("center")
        private double[] center;
        @SerializedName("normal")
        private double[] normal;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Positions {

        @SerializedName("data")
        private float[] data;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Flight {

        /**
         * Speed in blocks per second without the boost.
         */
        @SerializedName("cruiseSpeed")
        private double cruiseSpeed;
        @SerializedName("boostSpeed")
        private double boostSpeed;
        @SerializedName("boostSeconds")
        private double boostSeconds;
        /**
         * How fast the sleigh turns while A or D is held, in degrees per second.
         */
        @SerializedName("turnRate")
        private double turnRate;
        /**
         * The turn rate is multiplied by this during the boost, so the boosted sleigh is harder to steer.
         */
        @SerializedName("boostTurnFactor")
        private double boostTurnFactor;
        @SerializedName("maxPitch")
        private double maxPitch;
        /**
         * How long after a boost the next one can be used, in seconds.
         */
        @SerializedName("boostCooldown")
        private double boostCooldown;
        /**
         * The flight area: a box. Beyond it the sleigh turns back toward the middle.
         */
        @SerializedName("minX")
        private double minX;
        @SerializedName("maxX")
        private double maxX;
        @SerializedName("minY")
        private double minY;
        @SerializedName("maxY")
        private double maxY;
        @SerializedName("minZ")
        private double minZ;
        @SerializedName("maxZ")
        private double maxZ;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Report {

        /**
         * The feet of the rider.
         */
        @SerializedName("pos")
        private double[] pos;
        @SerializedName("yaw")
        private float yaw;
        @SerializedName("boosting")
        private boolean boosting;
        /**
         * Where the sleigh is heading, so the others can see it moving on before the next report.
         */
        @SerializedName("pitch")
        private float pitch;
        /**
         * Blocks per second.
         */
        @SerializedName("speed")
        private double speed;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class PlayerState {

        @SerializedName("id")
        private String id;
        @SerializedName("name")
        private String name;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class State {

        @SerializedName("phase")
        private String phase;
        /**
         * The ring the receiver should fly through next, counting from 1.
         */
        @SerializedName("nextRing")
        private int nextRing;
        /**
         * Whether the ring to fly through next is gold for the receiver.
         */
        @SerializedName("nextGold")
        private boolean nextGold;
    }

}
