package dev.jhonnik.newyear.gift;

import dev.jhonnik.newyear.gift.delivery.Chimney;
import dev.jhonnik.newyear.gift.delivery.ChimneyMarkerData;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectData;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import org.bukkit.Location;

public class ChimneyMarkerObject extends WorldVisualObject {

    private final Chimney chimney;
    private final ChimneyMarkerData data;

    public ChimneyMarkerObject(Chimney chimney) {
        super(markerLocation(chimney));

        this.chimney = chimney;
        this.data = new ChimneyMarkerData();

        setVisibleWhenEmpty(false);

        data.setId(getId());
        data.setWorldId(chimney.worldId());
        data.setChimneyId(chimney.id());
        data.setPosition(MessageUtils.toArray(getLocation()));
        data.setInteractionSize(chimney.interactionSize());
    }

    public Chimney getChimney() {
        return chimney;
    }

    @Override
    public VisualObjectData serialize(VisualViewer viewer) {
        ChimneyMarkerData copy = new ChimneyMarkerData();
        copy.setId(data.getId());
        copy.setWorldId(data.getWorldId());
        copy.setChimneyId(data.getChimneyId());
        copy.setPosition(data.getPosition().clone());
        copy.setInteractionSize(data.getInteractionSize());
        return copy;
    }

    private static Location markerLocation(Chimney chimney) {
        Location location = chimney.location().clone();
        location.add(0, chimney.markerOffsetY(), 0);
        return location;
    }
}
