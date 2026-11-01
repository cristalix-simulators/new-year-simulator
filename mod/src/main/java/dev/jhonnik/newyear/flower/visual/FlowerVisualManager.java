package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestPayload;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestStatePayload;
import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.input.Mouse;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class FlowerVisualManager implements VisualManager<FlowerVisualData, FlowerVisual> {

    private final Map<UUID, FlowerVisual> flowers = new HashMap<>();
    private final FlowerHoverInfo hoverInfo = new FlowerHoverInfo();

    private UUID harvestingFlowerId;

    private final TopHudVisibility topHudVisibility;

    public FlowerVisualManager(TopHudVisibility topHudVisibility) {
        this.topHudVisibility = topHudVisibility;
    }

    @Override
    public void init() {
        Overlay.add(hoverInfo);

        Enginex.registerEvent(
                GameTickPre.class,
                event -> updateHarvestInput()
        );

        MessageService.registerListener(
                FlowerHarvestStatePayload.class,
                FlowerHarvestStatePayload.CHANNEL,
                this::handleHarvestState
        );
    }

    @Override
    public String getType() {
        return FlowerVisualData.TYPE;
    }

    @Override
    public FlowerVisual getVisualObject(UUID id) {
        return flowers.get(id);
    }

    @Override
    public void add(FlowerVisualData data) {
        FlowerVisual flower = new FlowerVisual(data);

        flowers.put(data.getId(), flower);
        WorldContext.add(flower);
    }

    @Override
    public void remove(FlowerVisual flower) {
        UUID flowerId = flower.getObjectId();

        if (Objects.equals(harvestingFlowerId, flowerId)) {
            harvestingFlowerId = null;
        }

        flowers.remove(flowerId);
        WorldContext.remove(flower);
    }

    @Override
    public void update(FlowerVisual flower, FlowerVisualData data) {
        flower.applyData(data);
    }

    public FlowerVisual getHoveredFlower() {
        return (FlowerVisual) BoundingBoxUtil.getClosestVisibleElement(flowers.values());
    }

    private void handleHarvestState(FlowerHarvestStatePayload payload) {
        FlowerVisual flower = flowers.get(payload.getFlowerId());

        if (flower == null) {
            return;
        }

        if (payload.isHarvesting() && !Objects.equals(harvestingFlowerId, payload.getFlowerId())) {
            return;
        }

        flower.applyHarvestState(payload);

        if (!payload.isHarvesting() && Objects.equals(harvestingFlowerId, payload.getFlowerId())) {
            harvestingFlowerId = null;
        }
    }

    private void updateHarvestInput() {
        if (Enginex.getScreen() != null) {
            hideHoverInfo();
            stopHarvest();
            return;
        }

        FlowerVisual hoveredFlower = getHoveredFlower();

        if (hoveredFlower == null) {
            hideHoverInfo();
            stopHarvest();
            return;
        }

        if (!hoveredFlower.isWithinHarvestDistance()) {
            hideHoverInfo();
            stopHarvest();
            return;
        }

        UUID hoveredFlowerId = hoveredFlower.getObjectId();
        boolean rightButtonDown = Mouse.isButtonDown(1);
        boolean harvesting = Objects.equals(harvestingFlowerId, hoveredFlowerId);

        hoverInfo.update(hoveredFlower.getData(), rightButtonDown && harvesting);

        hoverInfo.setEnabled(true);
        topHudVisibility.setBlocked(TopHudBlocker.FLOWER_HOVER, true);

        if (!rightButtonDown) {
            stopHarvest();
            return;
        }

        if (harvesting) {
            return;
        }

        stopHarvest();
        startHarvest(hoveredFlowerId);

        hoverInfo.update(hoveredFlower.getData(), true);
    }

    private void hideHoverInfo() {
        hoverInfo.setEnabled(false);
        topHudVisibility.setBlocked(TopHudBlocker.FLOWER_HOVER, false);
    }

    private void startHarvest(UUID flowerId) {
        harvestingFlowerId = flowerId;

        MessageService.get().sendJson(
                FlowerHarvestPayload.CHANNEL,
                new FlowerHarvestPayload(flowerId, true)
        );
    }

    private void stopHarvest() {
        if (harvestingFlowerId == null) {
            return;
        }

        UUID flowerId = harvestingFlowerId;
        harvestingFlowerId = null;

        MessageService.get().sendJson(
                FlowerHarvestPayload.CHANNEL,
                new FlowerHarvestPayload(flowerId, false)
        );
    }
}
