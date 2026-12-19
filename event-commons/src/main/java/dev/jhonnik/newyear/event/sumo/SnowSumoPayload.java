package dev.jhonnik.newyear.event.sumo;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The messages of the snow sumo between the client and the arena realm.
 */
public final class SnowSumoPayload {
    /**
     * Server to client: the player is in a round or is not any more, when the dash is ready again and how long the
     * bonuses last.
     */
    public static final String HUD = "sim:sumo-hud";

    /**
     * Server to client: who has which bonus, for everybody in the round.
     */
    public static final String BONUSES = "sim:sumo-bonuses";

    /**
     * Client to server: the player pressed the key of the dash.
     */
    public static final String DASH = "sim:sumo-dash";

    private SnowSumoPayload() {
    }

    @NoArgsConstructor
    @Data
    public static class Dash {
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Hud {

        /**
         * Whether the controls are shown: the player is in a round and still plays.
         */
        @SerializedName("active")
        private boolean active;
        /**
         * Time until the dash can be used, in milliseconds, 0 when it can.
         */
        @SerializedName("dashReadyIn")
        private long dashReadyIn;
        /**
         * How long the dash takes to be ready again, in milliseconds.
         */
        @SerializedName("dashCooldown")
        private long dashCooldown;
        /**
         * How long a timed bonus lasts, in milliseconds, for the bar of its card.
         */
        @SerializedName("bonusDuration")
        private long bonusDuration;
        /**
         * The texture of every bonus by its name, for the icons. A bonus without one is drawn as a colored square.
         */
        @SerializedName("bonusTextures")
        private Map<String, String> bonusTextures = new HashMap<>();
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Bonuses {

        /**
         * Every timed bonus that is active now. It replaces what the client knew.
         */
        @SerializedName("entries")
        private List<Entry> entries = new ArrayList<>();
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Entry {

        @SerializedName("playerId")
        private String playerId;
        /**
         * The name of the bonus.
         */
        @SerializedName("bonus")
        private String bonus;
        /**
         * How long it still lasts, in milliseconds.
         */
        @SerializedName("endsIn")
        private long endsIn;
    }

}
