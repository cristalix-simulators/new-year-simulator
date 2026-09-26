package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.input.MousePress;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ChimneyMarkerManager implements VisualManager<ChimneyMarkerData, ChimneyMarker> {

    private final Map<UUID, ChimneyMarker> markers = new HashMap<>();

    @Override
    public void init() {
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null || event.getState() || event.getButton() != 1) {
                return;
            }

            ChimneyMarker marker = (ChimneyMarker) BoundingBoxUtil.getClosestVisibleElement(markers.values());

            if (marker == null || !marker.isActive()) {
                return;
            }

            MessageService.get().sendJson(
                    UseChimneyPayload.CHANNEL,
                    new UseChimneyPayload(
                            marker.getObjectId()
                    )
            );
        });
    }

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
        ChimneyMarker marker =
                new ChimneyMarker(data.getId());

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

