package dev.jhonnik.newyear.toy.machine;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.UUID;

@Data
public class ToyMachineVisualData implements VisualObjectData {

    public static final String TYPE = "new-year-toy-machine";

    @SerializedName("id")
    private UUID id;
    @SerializedName("machineName")
    private String machineName;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("modelDisplay")
    private ModelDisplay modelDisplay;

    @SerializedName("purchaseRequired")
    private boolean purchaseRequired;
    @SerializedName("donateProductId")
    private String donateProductId;

    @SerializedName("position")
    private double[] position;
    @SerializedName("rotation")
    private double[] rotation = {
    };
    @SerializedName("size")
    private double[] size = {
    };

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }
}
