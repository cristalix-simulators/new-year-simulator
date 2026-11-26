package dev.jhonnik.newyear.gift.sleigh;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public final class SleighStationData implements VisualObjectData {

    public static final String TYPE = "new-year-sleigh-station";

    @SerializedName("id")
    private UUID id;
    @SerializedName("position")
    private double[] position;
    @SerializedName("model")
    private ModelDisplay model;

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }
}
