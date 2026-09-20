package dev.jhonnik.newyear.toy.machine;

import dev.jhonnik.newyear.toy.machine.config.ToyMachineDefinition;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import org.bukkit.Location;

public class ToyMachineVisualObject extends WorldVisualObject {

    private final ToyMachineVisualData data = new ToyMachineVisualData();

    public ToyMachineVisualObject(Location location, ToyMachineDefinition definition) {
        super(location);

        data.setId(getId());
        data.setPosition(MessageUtils.toArray(location));
        data.setRotation(new double[] {location.getPitch(), location.getYaw(), 0});

        applyDefinition(definition);
    }

    private void applyDefinition(ToyMachineDefinition definition) {
        ModelDisplay modelDisplay = definition.getModelDisplay();

        data.setDisplayName(definition.getDisplayName());
        data.setModelDisplay(modelDisplay);

        data.setSize(
                modelDisplay.getSize() == null || modelDisplay.getSize().length == 0
                        ? new double[]{1, 1, 1}
                        : modelDisplay.getSize()
        );
    }

    @Override
    public VisualObjectData serialize(VisualViewer viewer) {
        return data;
    }
}
