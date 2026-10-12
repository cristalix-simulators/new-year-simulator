package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.gift.delivery.Chimney;
import dev.jhonnik.newyear.gift.delivery.ChimneyMarkerData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

public final class ChimneyMarkerObject extends WorldVisualObject {

    public ChimneyMarkerObject(Chimney chimney) {
        super(markerLocation(chimney));
        setVisibleWhenEmpty(false);
    }

    @Override
    public VisualObjectData serialize(VisualViewer viewer) {
        ChimneyMarkerData data = new ChimneyMarkerData();

        data.setId(getId());
        data.setPosition(MessageUtils.toArray(getLocation()));

        return data;
    }

    private static Location markerLocation(Chimney chimney) {
        return chimney.location().clone().add(0, chimney.markerOffsetY(), 0);
    }
}