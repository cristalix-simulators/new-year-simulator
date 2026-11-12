package dev.jhonnik.newyear.santa.visual;

import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.jhonnik.newyear.santa.SantaEventPhase;
import dev.jhonnik.newyear.santa.menu.SantaBagMenuManager;
import dev.jhonnik.newyear.santa.roll.SantaRollManager;
import dev.matswuuu.simulator.visual.VisualManager;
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

        Enginex.registerEvent(
                GameTickPre.class,
                event -> updateInput()
        );
    }

    private void updateInput() {
        boolean down = Mouse.isButtonDown(1);

        if (Enginex.getScreen() != null || rollManager.isBusy()) {
            hideHoverInfo();
            return;
        }

        List<SantaVisual> bags = new ArrayList<>();

        for (SantaVisual visual : objects.values()) {
            SantaVisualData data = visual.getData();

            if (data.getKind() == SantaVisualKind.BAG
                    && data.isModelVisible()
                    && data.getPhase() == SantaEventPhase.COLLECTING) {
                bags.add(visual);
            }
        }

        SantaVisual hovered = (SantaVisual) BoundingBoxUtil.getClosestVisibleElement(bags);

        if (hovered == null) {
            hideHoverInfo();
            return;
        }

        SantaVisualData data = hovered.getData();
        boolean withinDistance = isWithinInteractionDistance(data);

        hoverInfo.update(data, withinDistance);
        hoverInfo.setEnabled(true);
        topHudVisibility.setBlocked(TopHudBlocker.SANTA_BAG_HOVER, true);
    }

    public boolean hasInteractionTarget() {
        return findInteractionTarget() != null;
    }

    public boolean tryInteract() {
        SantaVisual hovered = findInteractionTarget();

        if (hovered == null) {
            return false;
        }

        SantaVisualData data = hovered.getData();

        if (!isWithinInteractionDistance(data)) {
            return true;
        }

        if (data.getKind() == SantaVisualKind.BAG) {
            if (!rollManager.isBusy()) {
                bagMenuManager.requestOpen(data.getWorldId());
            }
        } else if (data.getKind() == SantaVisualKind.DROP) {
            rollManager.requestPickup(data.getDropId());
        }

        return true;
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
