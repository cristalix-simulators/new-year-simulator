package dev.jhonnik.newyear.santa.visual;

import dev.jhonnik.newyear.gift.sleigh.SleighManager;
import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.jhonnik.newyear.santa.SantaEventPhase;
import dev.jhonnik.newyear.santa.menu.SantaBagMenuManager;
import dev.jhonnik.newyear.santa.roll.SantaRollManager;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;

import org.lwjgl.input.Mouse;

import java.util.*;

public final class SantaVisualManager implements VisualManager<SantaVisualData, SantaVisual> {

    private final Map<UUID, SantaVisual> objects = new HashMap<>();

    private final SantaBagMenuManager bagMenuManager;
    private final SantaBagHoverInfo hoverInfo = new SantaBagHoverInfo();
    private final TopHudVisibility topHudVisibility;
    private final SantaRollManager rollManager;
    private boolean rightButtonDown;

    public SantaVisualManager(
            SantaBagMenuManager bagMenuManager,
            TopHudVisibility topHudVisibility,
            SantaRollManager rollManager
    ) {
        this.bagMenuManager = bagMenuManager;
        this.topHudVisibility = topHudVisibility;
        this.rollManager = rollManager;
    }

    @Override
    public void init() {
        Overlay.add(hoverInfo);

        Enginex.registerEvent(GameTickPre.class, event -> updateInput());
        Enginex.registerEvent(MousePress.class, event -> {
            if (event.getButton() == 1 && !SleighManager.isFlying() && findInteractionTarget() != null) {
                event.setCancelled(true);
            }
        });
    }

    private void updateInput() {
        boolean pressed = Mouse.isButtonDown(1);
        SantaVisual hovered = SleighManager.isFlying() ? null : findInteractionTarget();
        if (pressed && !rightButtonDown && hovered != null) {
            interact(hovered.getData());
        }
        rightButtonDown = pressed;

        if (rollManager.isBusy()) {
            hideHoverInfo();
            return;
        }

        if (hovered == null || hovered.getData().getKind() != SantaVisualKind.BAG
                || !isWithinInteractionDistance(hovered.getData())) {
            hideHoverInfo();
            return;
        }

        hoverInfo.update(hovered.getData());
        hoverInfo.setEnabled(true);
        topHudVisibility.setBlocked(TopHudBlocker.SANTA_BAG_HOVER, true);
    }

    private void interact(SantaVisualData data) {
        if (rollManager.isBusy() || !isWithinInteractionDistance(data)) {
            return;
        }

        if (data.getKind() == SantaVisualKind.BAG) {
            bagMenuManager.requestOpen(data.getWorldId());
        } else if (data.getKind() == SantaVisualKind.DROP) {
            rollManager.requestPickup(data.getDropId());
        }
    }

    private SantaVisual findInteractionTarget() {
        if (Enginex.getScreen() != null) {
            return null;
        }

        List<SantaVisual> candidates = new ArrayList<>();

        for (SantaVisual visual : objects.values()) {
            SantaVisualData data = visual.getData();

            if (!data.isModelVisible()) {
                continue;
            }

            boolean bag = data.getKind() == SantaVisualKind.BAG && data.getPhase() == SantaEventPhase.COLLECTING;

            boolean drop = data.getKind() == SantaVisualKind.DROP
                    && data.getDropId() != null
                    && data.getRemainingMovementMillis() <= 0
                    && data.getInteractionDistance() > 0;

            if (bag || drop) {
                candidates.add(visual);
            }
        }

        return (SantaVisual) BoundingBoxUtil.getClosestVisibleElement(candidates);
    }

    private boolean isWithinInteractionDistance(SantaVisualData data) {
        double[] position = data.getPosition();
        double distance = data.getInteractionDistance();

        if (position == null || position.length < 3 || distance <= 0) {
            return false;
        }

        MutableV3 playerPosition = Enginex.getGameSettings().getInterpolatedPlayerPos();

        double dx = playerPosition.getX() - position[0];
        double dy = playerPosition.getY() - position[1];
        double dz = playerPosition.getZ() - position[2];

        return dx * dx + dy * dy + dz * dz <= distance * distance;
    }

    private void hideHoverInfo() {
        hoverInfo.setEnabled(false);
        topHudVisibility.setBlocked(TopHudBlocker.SANTA_BAG_HOVER, false);
    }

    @Override
    public String getType() {
        return SantaVisualData.TYPE;
    }

    @Override
    public SantaVisual getVisualObject(UUID id) {
        return objects.get(id);
    }

    @Override
    public void add(SantaVisualData data) {
        SantaVisual visual = new SantaVisual(data);

        objects.put(data.getId(), visual);
        WorldContext.add(visual);
        visual.startFlightSound();
    }

    @Override
    public void remove(SantaVisual visual) {
        visual.stopFlightSound();
        objects.remove(visual.getObjectId());
        WorldContext.remove(visual);
    }

    @Override
    public void update(SantaVisual visual, SantaVisualData data) {
        visual.applyData(data);
    }

    @Override
    public void destroy() {
        for (SantaVisual visual : objects.values()) {
            visual.stopFlightSound();
        }
    }
}
