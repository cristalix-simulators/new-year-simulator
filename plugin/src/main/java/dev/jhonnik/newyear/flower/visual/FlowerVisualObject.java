package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;

import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public class FlowerVisualObject extends WorldVisualObject {

    private final FlowerVisualData data;

    public FlowerVisualObject(
            Location location,
            FlowerDefinition definition
    ) {
        super(location);

        this.data = new FlowerVisualData();
        data.setId(getId());
        data.setPosition(MessageUtils.toArray(location));
        randomizeYaw();

        setDefinition(definition);
    }

    public void setDefinition(FlowerDefinition definition) {
        ModelDisplay modelDisplay = definition.getModelDisplay();

        data.setFlowerName(definition.getName());
        data.setDisplayName(definition.getDisplayName());
        data.setDescription(definition.getDescription());
        data.setRarity(definition.getRarity());
        data.setModelDisplay(modelDisplay);

        data.setSize(orDefault(modelDisplay.getSize(), new double[]{1, 1, 1}));
    }

    public void randomizeYaw() {
        double yaw = ThreadLocalRandom.current().nextDouble(360.0);
        data.setRotation(new double[]{0, yaw, 0});
    }

    public void setHealth(BigNumber health, BigNumber maxHealth) {
        data.setHealth(health);
        data.setMaxHealth(maxHealth);
    }

    @Override
    public VisualObjectData serialize(VisualViewer viewer) {
        return data.copy();
    }

    public void setLevel(int level) {
        data.setLevel(level);
    }

    private double[] orDefault(double[] value, double[] defaultValue) {
        if (value == null || value.length == 0) {
            return defaultValue;
        }
        return value;
    }
}
