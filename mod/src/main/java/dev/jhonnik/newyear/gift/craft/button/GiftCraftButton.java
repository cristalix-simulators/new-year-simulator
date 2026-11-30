package dev.jhonnik.newyear.gift.craft.button;

import dev.jhonnik.newyear.ui.CraftStationButton;
import gg.cristalix.enginex.math.V3;

import java.util.UUID;

public class GiftCraftButton extends CraftStationButton {

    public GiftCraftButton(UUID objectId) {
        super(objectId, 0.3, new V3(5, 1, -0.02));
    }

    public void applyData(GiftCraftButtonData data) {
        applyData(data.getSize(), data.getPos(), data.getRotation(), data.getText(), data.getTexture());
    }

}
