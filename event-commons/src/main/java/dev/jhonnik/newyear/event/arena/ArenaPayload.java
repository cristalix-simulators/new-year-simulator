package dev.jhonnik.newyear.event.arena;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What every arena game shows the same way: the briefing before the start, the countdown, the top bar with the
 * standings, the feed of what happens, the banners and the results. All texts are translation keys, with their arguments already in.
 */
public final class ArenaPayload {

    /**
     * Server to client: the briefing, sent when the phase or the list of players changes, and to a late client.
     */
    public static final String BRIEFING = "sim:arena-briefing";
    /**
     * Server to client: the state of the running game, sent when it changes.
     */
    public static final String HUD = "sim:arena-hud";
    /**
     * Server to client: a big message in the middle of the screen for a moment.
     */
    public static final String BANNER = "sim:arena-banner";
    /**
     * Server to client: a line about something that happened, for the feed under the standings.
     */
    public static final String FEED = "sim:arena-feed";
    /**
     * Server to client: the game is over.
     */
    public static final String RESULTS = "sim:arena-results";

    /**
     * Players are still on their way, the briefing is open.
     */
    public static final String PHASE_WAITING = "WAITING";
    /**
     * Everybody is here, the briefing is open and counts down.
     */
    public static final String PHASE_BRIEFING = "BRIEFING";
    /**
     * The briefing is closed, the last seconds before the start.
     */
    public static final String PHASE_LAUNCH = "LAUNCH";
    public static final String PHASE_PLAYING = "PLAYING";

    public static final String STYLE_INFO = "INFO";
    public static final String STYLE_GOOD = "GOOD";
    public static final String STYLE_DANGER = "DANGER";

    /**
     * A key of a control: {@code code:<number>} for a key of the keyboard, {@code bind:<description>} for a key the
     * player can set, anything else is a text, usually the picture of a mouse button.
     */
    public static final String KEY_CODE = "code:";
    public static final String KEY_BIND = "bind:";

    private ArenaPayload() {
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Briefing {

        /**
         * One of the {@code PHASE_} constants.
         */
        @SerializedName("phase")
        private String phase;
        /**
         * How long the phase still lasts and how long it lasts at all, in milliseconds.
         */
        @SerializedName("millisLeft")
        private long millisLeft;
        @SerializedName("millisTotal")
        private long millisTotal;
        @SerializedName("guide")
        private Guide guide;
        @SerializedName("players")
        private List<Participant> players = new ArrayList<>();
        /**
         * How many players are expected.
         */
        @SerializedName("expected")
        private int expected;
    }

    /**
     * A player who takes part: the id finds the skin, the name is shown.
     */
    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Participant {

        @SerializedName("id")
        private UUID id;
        @SerializedName("name")
        private String name;
    }

    /**
     * How a game is played.
     */
    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Guide {

        @SerializedName("title")
        private String title;
        @SerializedName("goal")
        private String goal;
        @SerializedName("rules")
        private List<String> rules = new ArrayList<>();
        @SerializedName("controls")
        private List<Control> controls = new ArrayList<>();
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Control {

        @SerializedName("keys")
        private List<String> keys = new ArrayList<>();
        @SerializedName("text")
        private String text;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Hud {

        /**
         * Time left of the game in milliseconds, 0 while no clock runs.
         */
        @SerializedName("timeLeft")
        private long timeLeft;
        /**
         * The main number of the game, next to the clock.
         */
        @SerializedName("headline")
        private String headline;
        @SerializedName("standings")
        private List<Row> standings = new ArrayList<>();
        /**
         * Own numbers under the standings.
         */
        @SerializedName("stats")
        private List<String> stats = new ArrayList<>();
        /**
         * Set for a player who only watches: why, empty for a player who plays.
         */
        @SerializedName("note")
        private String note;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Row {

        @SerializedName("place")
        private int place;
        @SerializedName("name")
        private String name;
        @SerializedName("value")
        private String value;
        @SerializedName("own")
        private boolean own;
        /**
         * Whether the player is out of the game.
         */
        @SerializedName("out")
        private boolean out;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Banner {

        @SerializedName("text")
        private String text;
        /**
         * One of the {@code STYLE_} constants.
         */
        @SerializedName("style")
        private String style;
        @SerializedName("millis")
        private long millis;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Feed {

        @SerializedName("text")
        private String text;
        /**
         * One of the {@code STYLE_} constants.
         */
        @SerializedName("style")
        private String style;
    }

    @NoArgsConstructor
    @AllArgsConstructor
    @Data
    public static class Results {

        /**
         * How it ended for everybody, such as a victory over the boss; empty when the place says it all.
         */
        @SerializedName("title")
        private String title;
        /**
         * One line about how it ended.
         */
        @SerializedName("summary")
        private String summary;
        /**
         * The place of the receiver, 0 for a player who only watched.
         */
        @SerializedName("place")
        private int place;
        @SerializedName("victory")
        private boolean victory;
        /**
         * What the values of the rows are.
         */
        @SerializedName("valueTitle")
        private String valueTitle;
        @SerializedName("rows")
        private List<Row> rows = new ArrayList<>();
        /**
         * When the player is taken back, in milliseconds.
         */
        @SerializedName("returnIn")
        private long returnIn;
    }

}
