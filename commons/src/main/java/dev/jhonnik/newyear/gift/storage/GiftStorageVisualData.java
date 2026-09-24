package dev.jhonnik.newyear.gift.storage;

import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.UUID;

@Data
public class GiftStorageVisualData implements VisualObjectData {

    public static final String TYPE = "new-year-gift-storage";

    private UUID id;
    private String displayName;
    private int giftCount;
    private int giftCapacity;
    private ModelDisplay modelDisplay;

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