package dev.jhonnik.newyear.abuse;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Server to client: play the abuse roulette animation that lands on {@code titles[winnerIndex]}.
 */
@NoArgsConstructor
@AllArgsConstructor
@Data
public class AbuseRollClientPayload {

    public static final String CHANNEL = "sim:abuse-roll";

    /**
     * Who spun the roulette, empty when unknown.
     */
    @SerializedName("initiatorName")
    private String initiatorName;
    @SerializedName("titles")
    private List<String> titles;
    @SerializedName("winnerIndex")
    private int winnerIndex;
    @SerializedName("durationMillis")
    private long durationMillis;
    /**
     * The strip behind each title, 256x32, in the order of {@code titles}. An empty entry means no picture.
     */
    @SerializedName("banners")
    private List<String> banners;
    /**
     * What the won event does, a key of its description, may be {@code null}.
     */
    @SerializedName("winnerDescription")
    private String winnerDescription;
    /**
     * File of the sound of the won event, empty for none.
     */
    @SerializedName("winnerSound")
    private String winnerSound;

}
