package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.event.input.MousePress;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.input.MouseLeftClickEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.Arrays;
import java.util.Collections;
import java.util.Objects;
import java.util.function.BooleanSupplier;

final class SleighStationVisual implements Bean {

    private static final double STATION_DISTANCE = 4;
    private final TopHudVisibility topHudVisibility;
    private final BooleanSupplier openMenu;
    private final SleighHoverInfo stationHover = new SleighHoverInfo();
    private WorldBedrockModel parked;
    private World parkedWorld;
    private double[] parkedAt;
    private ModelDisplay parkedDisplay;

    SleighStationVisual(TopHudVisibility topHudVisibility, BooleanSupplier openMenu) {
        this.topHudVisibility = topHudVisibility;
        this.openMenu = openMenu;
    }

    @Override
    public void init() {
        Overlay.get().addChild(stationHover);
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() != null || !event.getState()) {
                return;
            }
            if ((event.getButton() == 0 || event.getButton() == 1) && openStationFromLook()) {
                event.setCancelled(true);
            }
        });
    }

    void update(SleighPayload.View view) {
        if (view == null || view.isFlying() || view.getStation() == null || view.getStationModel() == null) {
            clear();
            return;
        }
        World current = Enginex.getMinecraft().getWorld();
        double[] pos = view.getStation();
        if (parked != null && parkedWorld == current && Arrays.equals(parkedAt, pos)

                && Objects.equals(parkedDisplay, view.getStationModel())) {
            return;
        }
        clear();
        parkedWorld = current;
        parkedAt = pos.clone();
        parkedDisplay = view.getStationModel();
        final ModelDisplay display = parkedDisplay;
        parked = new WorldBedrockModel(display.getPath()) {
            @Override
            public String getForceTexture() {
                return display.getTexturePath();
            }
        };
        double[] offset = display.getPos();
        parked.setPos(new V3(pos[0] + component(offset, 0), pos[1] + component(offset, 1),
                pos[2] + component(offset, 2)));
        parked.setScale(view.getStationModel().getScale());
        double[] rotation = display.getRotation();
        parked.setRotation(new V3(component(rotation, 0), component(rotation, 1), component(rotation, 2)));
        parked.setSize(new V3(48, 32, 64));
        parked.setInteractive(true);
        parked.setWorldRenderDistance(96);
        parked.setEnableFrustumCulling(false);
        if (view.getStationModel().getAnimation() != null) {
            parked.setAnimation(view.getStationModel().getAnimation());
        }
        parked.registerEvent(MouseLeftClickEvent.class, event -> openStationFromLook());
        WorldContext.get().addChild(parked);
        tick();
    }

    private boolean openStationFromLook() {
        return isLookingAtStation() && openMenu.getAsBoolean();
    }

    private boolean isLookingAtStation() {
        if (parked == null || parkedWorld != Enginex.getMinecraft().getWorld()
                || Enginex.getMinecraft().getPlayer() == null) {
            return false;
        }
        double distanceSquared = Enginex.getGameSettings().getInterpolatedPlayerPos().squaredDistance(parked.getPos());
        return distanceSquared <= STATION_DISTANCE * STATION_DISTANCE
                && BoundingBoxUtil.getClosestVisibleElement(Collections.singletonList(parked)) == parked;
    }

    void tick() {
        boolean hovered = Enginex.getScreen() == null && !Enginex.getGameSettings().isChatScreenOpened()
                && isLookingAtStation();
        stationHover.setEnabled(hovered);
        topHudVisibility.setBlocked(TopHudBlocker.SLEIGH_HOVER, hovered);
    }

    private static double component(double[] values, int index) {
        return values != null && values.length > index ? values[index] : 0;
    }

    void clear() {
        stationHover.setEnabled(false);
        topHudVisibility.setBlocked(TopHudBlocker.SLEIGH_HOVER, false);
        if (parked == null) {
            return;
        }
        WorldContext.get().removeChild(parked);
        if (parked.getModel() != null) {
            parked.getModel().resetContext(parked.getRenderId());
        }
        parked = null;
        parkedWorld = null;
        parkedAt = null;
    }

    @Override
    public void destroy() {
        clear();
        Overlay.get().removeChild(stationHover);
    }
}
