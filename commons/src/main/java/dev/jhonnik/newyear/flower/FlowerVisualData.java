package dev.jhonnik.newyear.flower;

import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.UUID;

@Data
public class FlowerVisualData implements VisualObjectData {

    public static final String TYPE = "new-year-flower";

    private UUID id;

    private String flowerName;
    private String displayName;
    private String description;
    private Rarity rarity;

    private ModelDisplay modelDisplay;

    private double[] position;
    private double[] rotation = {};
    private double[] size = {};

    private double harvestProgress;
    private long harvestDurationMillis;

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }
}
