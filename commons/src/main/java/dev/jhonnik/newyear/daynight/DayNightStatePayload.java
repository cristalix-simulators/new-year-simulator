package dev.jhonnik.newyear.daynight;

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

    public static final String CHANNEL = "sim:day-night-state";

    @SerializedName("phase")
    private DayNightPhase phase;
    @SerializedName("remainingMillis")
    private long remainingMillis;
    @SerializedName("durationMillis")
    private long durationMillis;
    @SerializedName("texturePath")
    private String texturePath;
}
