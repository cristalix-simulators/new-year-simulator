package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.visual.VisualManager;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class ChimneyMarkerManager implements VisualManager<ChimneyMarkerData, ChimneyMarker> {

    private final Map<UUID, ChimneyMarker> markers = new HashMap<>();

    @Override
    public String getType() {
        return ChimneyMarkerData.TYPE;
    }

    @Override
    public ChimneyMarker getVisualObject(UUID id) {
        return markers.get(id);
    }

    @Override
    public void add(ChimneyMarkerData data) {
        ChimneyMarker previous = markers.remove(data.getId());

        if (previous != null) {
            WorldContext.remove(previous);
        }

        ChimneyMarker marker = new ChimneyMarker(data.getId());

        marker.applyData(data);
        markers.put(data.getId(), marker);

        WorldContext.add(marker);
    }

    @Override
    public void remove(ChimneyMarker marker) {
        markers.remove(marker.getObjectId());
        WorldContext.remove(marker);
    }

    @Override
    public void update(ChimneyMarker marker, ChimneyMarkerData data) {
        marker.applyData(data);
    }
}