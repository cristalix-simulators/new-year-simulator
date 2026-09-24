package dev.jhonnik.newyear.gift.storage.visual;

import dev.jhonnik.newyear.gift.storage.GiftStorageUsePayload;
import dev.jhonnik.newyear.gift.storage.GiftStorageVisualData;
import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.input.Mouse;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GiftStorageVisualManager implements VisualManager<GiftStorageVisualData, GiftStorageVisual> {

    private final Map<UUID, GiftStorageVisual> storages = new HashMap<>();
    private final GiftStorageHoverInfo hoverInfo = new GiftStorageHoverInfo();
    private final TopHudVisibility topHudVisibility;

    private boolean rightButtonWasDown;

    public GiftStorageVisualManager(TopHudVisibility topHudVisibility) {
        this.topHudVisibility = topHudVisibility;
    }

    @Override
    public void init() {
        Overlay.add(hoverInfo);

        Enginex.registerEvent(
                GameTickPre.class,
                event -> updateInteraction()
        );
    }

    @Override
    public String getType() {
        return GiftStorageVisualData.TYPE;
    }

    @Override
    public GiftStorageVisual getVisualObject(UUID id) {
        return storages.get(id);
    }

    @Override
    public void add(GiftStorageVisualData data) {
        GiftStorageVisual storage = new GiftStorageVisual(data);

        storages.put(data.getId(), storage);
        WorldContext.add(storage);
    }

    @Override
    public void remove(GiftStorageVisual storage) {
        storages.remove(storage.getObjectId());
        WorldContext.remove(storage);
    }

    @Override
    public void update(GiftStorageVisual storage, GiftStorageVisualData data) {
        storage.applyData(data);
    }

    private void updateInteraction() {
        boolean rightButtonDown = Mouse.isButtonDown(1);

        if (Enginex.getScreen() != null) {
            hideHoverInfo();
            rightButtonWasDown = rightButtonDown;
            return;
        }

        GiftStorageVisual storage = getHoveredStorage();

        if (storage == null) {
            hideHoverInfo();
        } else {
            hoverInfo.update(storage.getData());
            hoverInfo.setEnabled(true);
            topHudVisibility.setBlocked(TopHudBlocker.GIFT_STORAGE_HOVER, true);
        }

        if (rightButtonDown && !rightButtonWasDown && storage != null) {
            MessageService.get().sendJson(
                    GiftStorageUsePayload.CHANNEL,
                    new GiftStorageUsePayload(storage.getObjectId())
            );
        }

        rightButtonWasDown = rightButtonDown;
    }

    private void hideHoverInfo() {
        hoverInfo.setEnabled(false);
        topHudVisibility.setBlocked(TopHudBlocker.GIFT_STORAGE_HOVER, false);
    }

    private GiftStorageVisual getHoveredStorage() {
        return (GiftStorageVisual) BoundingBoxUtil.getClosestVisibleElement(storages.values());
    }
}