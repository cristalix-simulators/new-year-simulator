package dev.jhonnik.newyear.gift.sleigh.station;

import dev.jhonnik.newyear.gift.delivery.config.GiftDeliveryConfig;
import dev.jhonnik.newyear.gift.sleigh.SleighStationData;
import dev.jhonnik.newyear.gift.sleigh.config.SleighConfig;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.visual.VisualViewer;
import dev.matswuuu.simulator.visual.WorldVisualObject;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.List;

@Slf4j
public final class SleighStationService {

    private static final double INTERACTION_DISTANCE_SQUARED = 36;
    private final ConfigSupplier<GiftDeliveryConfig> config;
    private final SimulatorWorldService worldService;
    private final VisualObjectService visualObjectService;
    private final List<Station> stations = new ArrayList<>();

    public SleighStationService(ConfigSupplier<GiftDeliveryConfig> config, SimulatorWorldService worldService,
                               VisualObjectService visualObjectService) {
        this.config = config;
        this.worldService = worldService;
        this.visualObjectService = visualObjectService;
        init(config.get());
        config.onReload(ignored -> clear(), this::init);
    }

    public Location find(NewYearPlayer player) {
        SimulatorWorld world = player.getCurrentWorld();
        return world == null ? null : find(world, config.get().getSleigh());
    }

    private Location find(SimulatorWorld world, SleighConfig settings) {
        return world.getMap().getPoint(settings.getStationPoint())
                .map(point -> point.getAdjustedLocation())
                .orElseGet(() -> world.getMap().requirePoint("spawn")
                        .getAdjustedLocation().clone().add(4, 0, 0));
    }

    public boolean isNear(NewYearPlayer player) {
        Location location = find(player);
        return location != null && location.getWorld().equals(player.getPlayer().getWorld())
                && location.distanceSquared(player.getPlayer().getLocation()) <= INTERACTION_DISTANCE_SQUARED;
    }

    private void init(GiftDeliveryConfig config) {
        SleighConfig settings = config.getSleigh();
        ModelDisplay source = settings.getStationModel() == null ? settings.getModel() : settings.getStationModel();
        if (!settings.isEnabled() || source == null || !source.isValid()) {
            log.warn("Sleigh stations skipped. enabled={}, modelPath={}",
                    settings.isEnabled(), source == null ? null : source.getPath());
            return;
        }

        for (SimulatorWorld world : worldService.getWorlds()) {
            Location location = find(world, settings);
            ModelDisplay display = source.copy();
            double[] size = source.getSize();
            display.setSize(size == null ? null : size.clone());
            double[] rotation = source.getRotation();
            display.setRotation(new double[] {
                    location.getPitch() + component(rotation, 0),
                    location.getYaw() + component(rotation, 1),
                    component(rotation, 2)
            });
            Station station = new Station(location, display);
            visualObjectService.addVisualObjects(station);
            stations.add(station);
            log.info("Registered sleigh station. worldId={}, id={}, x={}, y={}, z={}, modelPath={}",
                    world.getId(), station.getId(), location.getX(), location.getY(), location.getZ(), display.getPath());
        }
        if (stations.isEmpty()) {
            log.warn("No sleigh stations registered. stationPoint={}", settings.getStationPoint());
        }
    }

    public void clear() {
        visualObjectService.removeVisualObjects(stations);
        stations.clear();
    }

    private static double component(double[] values, int index) {
        return values != null && values.length > index ? values[index] : 0;
    }

    private static final class Station extends WorldVisualObject {
        private final SleighStationData data;

        private Station(Location location, ModelDisplay display) {
            super(location);
            data = new SleighStationData(getId(), MessageUtils.toArray(location), display);
        }

        @Override
        public SleighStationData serialize(VisualViewer viewer) {
            return data;
        }
    }
}
