package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.color.palette.ButtonColor;
import gg.cristalix.enginex.element.button.Button;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class ChimneyMarker extends Button implements VisualObject {

    private final UUID objectId;

    public ChimneyMarker(UUID objectId) {
        this.objectId = objectId;

        setButtonColor(ButtonColor.BLUE);
        setCarveSize(2);
        setOutline(3);
        setText("Сдать подарок").setPos(0, 0, -0.02);
        getTextElement()
                .setScale(0.15)
                .setPos(new V3(0, 0, -0.02));

        setOrigin(new V3(0.5, 0.5, 0.5));
        VisualUtils.registerRotation(this);
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    public void applyData(ChimneyMarkerData data) {
        double height = data.getInteractionSize() * 12;
        double width = height * 2;

        setSize(new V3(width, height));
        setRenderSize(new V3(width, height, height));

        setPos(MessageUtils.from(data.getPosition()));
    }
}
