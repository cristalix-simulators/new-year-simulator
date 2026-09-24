package dev.jhonnik.newyear.toy.machine;

import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Objects;
import java.util.UUID;

public class ToyMachineVisual extends AbstractElement<ToyMachineVisual> implements VisualObject {

    private UUID objectId;
    @Getter
    private ToyMachineVisualData data;
    private WorldBedrockModel model;

    public ToyMachineVisual(ToyMachineVisualData data) {
        setOrigin(new V3(0.5, 0, 0.5));
        applyData(data);
    }

    public void applyData(ToyMachineVisualData data) {
        boolean modelChanged = this.data == null ||
                !Objects.equals(this.data.getModelDisplay(), data.getModelDisplay());

        this.data = data;
        this.objectId = data.getId();

        setPos(MessageUtils.from(data.getPosition()));
        setRotation(MessageUtils.from(data.getRotation()));
        setSize(MessageUtils.from(data.getSize()));

        if (!modelChanged) return;

        if (model != null) {
            removeChild(model);
        }

        model = WorldCompoundDisplay.createModel(data.getModelDisplay());
        model.setAlign(new V3(0.5, 0, 0.5));

        addChild(model);
    }

    @Override
    public ToyMachineVisual setSize(V3 size) {
        setRenderSize(new V3(size.getX(), size.getY(), size.getZ()).multiply(16));

        return super.setSize(size);
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
    }
}