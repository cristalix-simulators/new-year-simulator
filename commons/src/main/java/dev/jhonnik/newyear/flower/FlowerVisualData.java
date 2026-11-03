package dev.jhonnik.newyear.flower;

import dev.matswuuu.simulator.number.BigNumber;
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
    private int level;

    private ModelDisplay modelDisplay;

    private double[] position;
    private double[] rotation = {};
    private double[] size = {};

    private BigNumber health = BigNumber.ZERO;
    private BigNumber maxHealth = BigNumber.ZERO;

    @Override
    public String getType() {
        return TYPE;
    }

    @Override
    public String getKey() {
        return null;
    }

    public FlowerVisualData copy() {
        FlowerVisualData copy = new FlowerVisualData();

        copy.setId(id);
        copy.setFlowerName(flowerName);
        copy.setDisplayName(displayName);
        copy.setDescription(description);
        copy.setRarity(rarity);
        copy.setModelDisplay(modelDisplay);
        copy.setLevel(level);

        copy.setPosition(position == null ? null : position.clone());
        copy.setRotation(rotation == null ? null : rotation.clone());
        copy.setSize(size == null ? null : size.clone());

        copy.setHealth(health);
        copy.setMaxHealth(maxHealth);

        return copy;
    }
}
