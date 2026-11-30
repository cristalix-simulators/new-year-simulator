package dev.jhonnik.newyear.wrappingpaper.button;

import dev.jhonnik.newyear.ui.CraftStationButton;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class WrappingPaperCraftButton extends CraftStationButton {

    public WrappingPaperCraftButton(UUID objectId) {
        super(objectId, 0.23, new V3(6, 1, -0.02));
    }

    public void applyData(WrappingPaperCraftButtonData data) {
        applyData(data.getSize(), data.getPos(), data.getRotation(), data.getText(), data.getTexture());
    }

}
