package dev.jhonnik.newyear.daynight;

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
public class DayNightStatePayload {

    public static final String CHANNEL = NewYearChannel.CHANNEL_DAY_NIGHT_STATE;

    @SerializedName("phase")
    private DayNightPhase phase;
    @SerializedName("remainingMillis")
    private long remainingMillis;
    @SerializedName("durationMillis")
    private long durationMillis;
    @SerializedName("texturePath")
    private String texturePath;
}
