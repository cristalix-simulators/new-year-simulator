package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.NewYearChannel;

import com.google.gson.annotations.SerializedName;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TreeFocusPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_TREE_FOCUS;

    @SerializedName("visible")
    private boolean visible;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("level")
    private int level;
    @SerializedName("durability")
    private int durability;
    @SerializedName("maxDurability")
    private int maxDurability;
    @SerializedName("remainingCooldownMillis")
    private long remainingCooldownMillis;
    @SerializedName("totalCooldownMillis")
    private long totalCooldownMillis;

    public static TreeFocusPayload hidden() {
        return new TreeFocusPayload(
                false,
                null,
                0,
                0,
                0,
                0,
                0
        );
    }
}
