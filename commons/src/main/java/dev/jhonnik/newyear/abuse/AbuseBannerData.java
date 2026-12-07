package dev.jhonnik.newyear.abuse;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.Display;
import lombok.Data;

import java.util.UUID;

/**
 * The banner of the abuse roulette in the world: a timer, the roulette item and the button that sells it.
 * The client counts the timer down, so the banner is sent only when the state of the abuses changes.
 */
@Data
public class AbuseBannerData implements VisualObjectData {

    public static final String TYPE = "ny-abuse-banner";
    public static final String CLICK_CHANNEL = "sim:ny-banner-click";

    @SerializedName("id")
    private UUID id;
    @SerializedName("key")
    private String key;
    @SerializedName("pos")
    private double[] pos;
    @SerializedName("rotation")
    private double[] rotation;
    @SerializedName("display")
    private Display display;
    /**
     * An event is going on.
     */
    @SerializedName("running")
    private boolean running;
    /**
     * The text of the badge on top, may be {@code null}.
     */
    @SerializedName("caption")
    private String caption;
    /**
     * The big line under the badge, may be {@code null}.
     */
    @SerializedName("title")
    private String title;
    /**
     * What replaces the caption when the timer is over.
     */
    @SerializedName("expiredCaption")
    private String expiredCaption;
    /**
     * What replaces the title when the timer is over.
     */
    @SerializedName("expiredTitle")
    private String expiredTitle;
    /**
     * 0 means there is no timer.
     */
    @SerializedName("remainingMillis")
    private long remainingMillis;
    @SerializedName("price")
    private int price;
    @SerializedName("discount")
    private double discount;

    @Override
    public UUID getId() {
        return id;
    }

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return key;
    }

}
