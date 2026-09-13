package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;

@Slf4j
public class FlowerVisualObject extends WorldVisualObject {

    private final FlowerVisualData data;

    public FlowerVisualObject(Location location, FlowerDefinition definition) {
        super(location);

        this.data = new FlowerVisualData();
        data.setId(getId());
        data.setPosition(MessageUtils.toArray(location));
        data.setRotation(new double[]{0, 0, 0});

        setDefinition(definition);
        setHarvestProgress(0);
    }

    public void setDefinition(FlowerDefinition definition) {
        ModelDisplay modelDisplay = definition.getModelDisplay();

        data.setFlowerName(definition.getName());
        data.setDisplayName(definition.getDisplayName());
        data.setDescription(definition.getDescription());
        data.setRarity(definition.getRarity());
        data.setModelDisplay(modelDisplay);
        data.setHarvestDurationMillis(definition.getHarvestDuration().toMillis());

        data.setSize(orDefault(modelDisplay.getSize(), new double[]{1, 1, 1}));
    }

    public void setHarvestProgress(double progress) {
        data.setHarvestProgress(Math.max(0, Math.min(1, progress)));
    }

    @Override
    public VisualObjectData serialize(VisualViewer visualViewer) {
        return data;
    }

    private double[] orDefault(double[] value, double[] defaultValue) {
        if (value == null || value.length == 0) {
            return defaultValue;
        }
        return value;
    }
}
