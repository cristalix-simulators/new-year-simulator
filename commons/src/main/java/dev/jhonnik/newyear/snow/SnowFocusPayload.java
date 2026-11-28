package dev.jhonnik.newyear.snow;

import com.google.gson.annotations.SerializedName;
import dev.jhonnik.newyear.NewYearChannel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SnowFocusPayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_SNOW_FOCUS;

    @SerializedName("layers")
    private int layers;
    @SerializedName("health")
    private int health;
    @SerializedName("maxHealth")
    private int maxHealth;
    @SerializedName("mining")
    private boolean mining;
}
