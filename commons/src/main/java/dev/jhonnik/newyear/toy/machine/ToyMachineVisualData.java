package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.UUID;

@Data
public class ToyMachineVisualData implements VisualObjectData {

    public static final String TYPE = "new-year-toy-machine";

    private UUID id;
    private String machineName;
    private String displayName;
    private ModelDisplay modelDisplay;

    private long cooldownEndsAt;

    private boolean purchaseRequired;
    private String donateProductId;

    private double[] position;
    private double[] rotation = {};
    private double[] size = {};

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }
}
