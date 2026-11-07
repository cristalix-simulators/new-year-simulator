package dev.jhonnik.newyear.flower;

import com.google.gson.annotations.SerializedName;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.rare.Rarity;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.Data;

import java.util.UUID;

@Data
public class FlowerVisualData implements VisualObjectData {

    public static final String TYPE = "new-year-flower";

    @SerializedName("id")
    private UUID id;

    @SerializedName("flowerName")
    private String flowerName;
    @SerializedName("displayName")
    private String displayName;
    @SerializedName("description")
    private String description;
    @SerializedName("rarity")
    private Rarity rarity;
    @SerializedName("level")
    private int level;

    @SerializedName("modelDisplay")
    private ModelDisplay modelDisplay;

    @SerializedName("position")
    private double[] position;
    @SerializedName("rotation")
    private double[] rotation = {};
    @SerializedName("size")
    private double[] size = {};

    @SerializedName("health")
    private BigNumber health = BigNumber.ZERO;
    @SerializedName("maxHealth")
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
