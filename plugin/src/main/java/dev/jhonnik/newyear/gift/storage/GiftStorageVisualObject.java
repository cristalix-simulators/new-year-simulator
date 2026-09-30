package dev.jhonnik.newyear.gift.storage;

import dev.jhonnik.newyear.gift.storage.config.GiftStorageDefinition;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import org.bukkit.Location;

public class GiftStorageVisualObject extends WorldVisualObject {

    private final GiftStorageVisualData data = new GiftStorageVisualData();

    public GiftStorageVisualObject(Location location, GiftStorageDefinition definition) {
        super(location);

        data.setId(getId());
        data.setDisplayName(definition.getDisplayName());
        data.setPosition(MessageUtils.toArray(location));
        data.setRotation(new double[] {
                location.getPitch(),
                location.getYaw(),
                0
        });

        ModelDisplay modelDisplay = definition.getModelDisplay();

        data.setModelDisplay(modelDisplay);
        data.setSize(
                modelDisplay.getSize() == null
                        || modelDisplay.getSize().length == 0
                        ? new double[] {1, 1, 1}
                        : modelDisplay.getSize()
        );
    }

    @Override
    public VisualObjectData serialize(VisualViewer viewer) {
        NewYearPlayer player = (NewYearPlayer) viewer;

        GiftStorageVisualData result = new GiftStorageVisualData();
        result.setId(data.getId());
        result.setDisplayName(data.getDisplayName());
        result.setModelDisplay(data.getModelDisplay());
        result.setPosition(data.getPosition().clone());
        result.setRotation(data.getRotation().clone());
        result.setSize(data.getSize().clone());
        result.setGiftCount(player.getGiftStorage().size());
        result.setGiftCapacity(player.getEffectiveGiftStorageCapacity());

        return result;
    }
}