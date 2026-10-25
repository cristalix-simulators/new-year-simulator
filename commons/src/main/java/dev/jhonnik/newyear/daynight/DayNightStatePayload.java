package dev.jhonnik.newyear.daynight;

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

    private DayNightPhase phase;
    private long remainingMillis;
    private long durationMillis;
    private String texturePath;
}
