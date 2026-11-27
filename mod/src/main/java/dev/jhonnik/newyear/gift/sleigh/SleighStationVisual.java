package dev.jhonnik.newyear.gift.sleigh;

import dev.jhonnik.newyear.player.hud.tophud.TopHudBlocker;
import dev.jhonnik.newyear.player.hud.tophud.TopHudVisibility;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualManager;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.event.input.MousePress;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.math.boundingbox.util.BoundingBoxUtil;
import gg.cristalix.enginex.render.context.type.Overlay;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

final class SleighStationVisual implements VisualManager<SleighStationData, SleighStationVisual.Station> {

    private static final double HOVER_DISTANCE_SQUARED = 16;
    private static final double DEPARTURE_DISTANCE_SQUARED = 36;

    private final TopHudVisibility topHudVisibility;
    private final BooleanSupplier openMenu;
    private final SleighHoverInfo stationHover = new SleighHoverInfo();
    private final Map<UUID, Station> stations = new HashMap<>();

    SleighStationVisual(TopHudVisibility topHudVisibility, BooleanSupplier openMenu) {
        this.topHudVisibility = topHudVisibility;
        this.openMenu = openMenu;
    }

    @Override
    public void init() {
        Overlay.get().addChild(stationHover);
        Enginex.registerEvent(MousePress.class, event -> {
            if (Enginex.getScreen() == null && event.getState()
                    && (event.getButton() == 0 || event.getButton() == 1)
                    && isLookingAtStation() && openMenu.getAsBoolean()) {
                event.setCancelled(true);
            }
        });
    }

    @Override
    public String getType() {
        return SleighStationData.TYPE;
    }

    @Override
    public Station getVisualObject(UUID id) {
        return stations.get(id);
    }

    @Override
    public void add(SleighStationData data) {
        Station station = new Station(data.getId());
        stations.put(station.getObjectId(), station);
        update(station, data);
    }

    @Override
    public void update(Station station, SleighStationData data) {
        station.removeModel();
        station.position = MessageUtils.from(data.getPosition());
        ModelDisplay display = data.getModel();

        WorldBedrockModel model = WorldCompoundDisplay.createModel(display);
        double[] offset = display.getPos();
        station.setPos(offset == null ? station.position : station.position.add(MessageUtils.from(offset)));
        station.setRotation(MessageUtils.from(display.getRotation()));
        double[] size = display.getSize();
        if (size != null && size.length == 3) {
            V3 stationSize = MessageUtils.from(size);
            station.setSize(stationSize);
            station.setRenderSize(stationSize.multiply(16));
        }
        station.setEnabled(!SleighManager.isFlying());
        model.setAlign(new V3(0.5, 0, 0.5));
        model.setInteractive(false);

        station.model = model;
        station.addChild(model);
        WorldContext.add(station);
    }

    @Override
    public void remove(Station station) {
        stations.remove(station.getObjectId());
        station.removeModel();
    }

    private boolean isLookingAtStation() {
        if (SleighManager.isFlying() || Enginex.getMinecraft().getPlayer() == null || stations.isEmpty()) {
            return false;
        }

        List<Station> nearby = new ArrayList<>();
        for (Station station : stations.values()) {
            if (Enginex.getGameSettings().getInterpolatedPlayerPos()
                    .squaredDistance(station.getPos()) <= HOVER_DISTANCE_SQUARED) {
                nearby.add(station);
            }
        }
        return !nearby.isEmpty() && BoundingBoxUtil.getClosestVisibleElement(nearby) != null;
    }

    boolean isNearStation() {
        for (Station station : stations.values()) {
            if (Enginex.getGameSettings().getInterpolatedPlayerPos()
                    .squaredDistance(station.position) <= DEPARTURE_DISTANCE_SQUARED) {
                return true;
            }
        }
        return false;
    }

    void tick() {
        boolean visible = !SleighManager.isFlying();
        for (Station station : stations.values()) {
            station.setEnabled(visible);
        }
        boolean hovered = Enginex.getScreen() == null && !Enginex.getGameSettings().isChatScreenOpened()
                && isLookingAtStation();
        stationHover.setEnabled(hovered);
        topHudVisibility.setBlocked(TopHudBlocker.SLEIGH_HOVER, hovered);
    }

    void hideHint() {
        stationHover.setEnabled(false);
        topHudVisibility.setBlocked(TopHudBlocker.SLEIGH_HOVER, false);
    }

    @Override
    public void destroy() {
        hideHint();
        for (Station station : stations.values()) {
            station.removeModel();
        }
        stations.clear();
        Overlay.get().removeChild(stationHover);
    }

    static final class Station extends AbstractElement<Station> implements VisualObject {
        private final UUID id;
        private V3 position;
        private WorldBedrockModel model;

        private Station(UUID id) {
            this.id = id;
            setOrigin(new V3(0.5, 0, 0.5));
            setInteractive(true);
            setWorldRenderDistance(96);
            setEnableFrustumCulling(false);
        }

        @Override
        public UUID getObjectId() {
            return id;
        }

        @Override
        public void render(double partialTicks, double mouseX, double mouseY) {
        }

        private void removeModel() {
            if (model == null) {
                return;
            }
            WorldContext.remove(this);
            removeChild(model);
            if (model.getModel() != null) {
                model.getModel().resetContext(model.getRenderId());
            }
            model = null;
        }
    }
}
