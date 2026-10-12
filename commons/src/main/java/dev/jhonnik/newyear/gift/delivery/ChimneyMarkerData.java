package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.visual.VisualObjectData;
import lombok.Data;

import java.util.UUID;

@Data
public class ChimneyMarkerData implements VisualObjectData {

    public static final String TYPE = "new-year-chimney-marker";

    private UUID id;
    private double[] position;

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }
}