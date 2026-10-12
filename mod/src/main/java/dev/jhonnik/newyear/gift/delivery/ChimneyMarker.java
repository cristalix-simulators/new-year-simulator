package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.text.WorldText;

import java.util.UUID;

public final class ChimneyMarker extends WorldText {

    public ChimneyMarker(UUID objectId) {
        super(objectId);

        setValue("§eБросьте подарок в трубу");
        setScale(0.24);
        setShadow(true);
        setInteractive(false);
        setWorldRenderDistance(64);

        VisualUtils.registerRotation(this);
    }

    public void applyData(ChimneyMarkerData data) {
        setPos(MessageUtils.from(data.getPosition()));
    }
}