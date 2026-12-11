package dev.jhonnik.newyear.weather;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.NewYearChannel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * Whether the client shows the falling snow, and how. Sent only when it changes: the setting of the player, the world
 * or the config. The client plays the snow by itself.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SnowfallPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_SNOWFALL;

    @SerializedName("enabled")
    private boolean enabled;

    /** How the snow falls, null when it is off. */
    @SerializedName("settings")
    private Settings settings;

    @Getter
    @Setter
    @NoArgsConstructor
    @EqualsAndHashCode
    public static final class Settings {

        /** How many flakes fall around the player at once. */
        @SerializedName("flakes")
        private int flakes;

        /** How far around the player, in blocks, the snow falls. */
        @SerializedName("radius")
        private double radius;

        /** The height of the snow around the player, in blocks: half above and half below. */
        @SerializedName("height")
        private double height;

        /** The size of a flake, in blocks. */
        @SerializedName("minSize")
        private double minSize;
        @SerializedName("maxSize")
        private double maxSize;

        /** How fast a flake falls, in blocks per second. */
        @SerializedName("minFallSpeed")
        private double minFallSpeed;
        @SerializedName("maxFallSpeed")
        private double maxFallSpeed;

        /** How far a flake sways to the side, in blocks, and how many times a second. */
        @SerializedName("swayAmplitude")
        private double swayAmplitude;
        @SerializedName("swayFrequency")
        private double swayFrequency;

        /** The wind that carries every flake, in blocks per second along the world axes. */
        @SerializedName("windX")
        private double windX;
        @SerializedName("windZ")
        private double windZ;

        /** The opacity of a flake near the player; it fades out to the edge of the snow. */
        @SerializedName("alpha")
        private double alpha;

        /** Blocks the snow falls through, as if there were none, such as the barriers above a map. */
        @SerializedName("ignoredBlocks")
        private List<String> ignoredBlocks = new ArrayList<>();
    }
}
