package dev.jhonnik.newyear.recycler;

import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.recycler.config.RecyclerConfig;
import dev.jhonnik.newyear.recycler.config.RecyclerStationConfig;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import gg.cristalix.wada.Wada;
import gg.cristalix.wada.common.world.collision.data.CollisionState;
import gg.cristalix.wada.component.tycoonplate.data.TycoonPlate;
import gg.cristalix.wada.math.V3;
import org.bukkit.Location;

public final class RecyclerStations {

    private final SimulatorWorldService worlds;
    private final VisualObjectService visuals;
    private final GameObjectService objects;
    private final RecyclerService recycler;
    private final ConfigSupplier<RecyclerConfig> config;

    public RecyclerStations(
            SimulatorWorldService worlds,
            VisualObjectService visuals,
            GameObjectService objects,
            RecyclerService recycler,
            ConfigSupplier<RecyclerConfig> config
    ) {
        this.worlds = worlds;
        this.visuals = visuals;
        this.objects = objects;
        this.recycler = recycler;
        this.config = config;
    }

    public void register() {
        RecyclerConfig value = config.get();

        for (RecyclerStationConfig stationConfig : value.getFlowers()) {
            registerStation(
                    stationConfig,
                    RecyclerService.Station.FLOWERS,
                    stationConfig.getTitle(),
                    stationConfig.getPlateLabel()
            );
        }

        for (RecyclerStationConfig stationConfig : value.getWood()) {
            registerStation(
                    stationConfig,
                    RecyclerService.Station.WOOD,
                    stationConfig.getTitle(),
                    stationConfig.getPlateLabel()
            );
        }
    }

    private void registerStation(
            RecyclerStationConfig stationConfig,
            RecyclerService.Station station,
            String title,
            String plateLabel
    ) {
        Location plateLocation = worlds.requireLocation(stationConfig.getPlatePoint());
        Location barLocation = worlds.requireLocation(stationConfig.getBarPoint());

        RecyclerBar bar = new RecyclerBar(
                barLocation,
                stationConfig.getBarSize(),
                title,
                station,
                stationConfig.getResourceLevel(),
                recycler,
                objects
        );
        visuals.addVisualObjects(bar);

        double[] plateSize = stationConfig.getPlateSize();

        TycoonPlate plate = TycoonPlate.builder()
                .location(plateLocation)
                .size(new V3(
                        plateSize[0],
                        plateSize[1],
                        plateSize[2]
                ))
                .hitboxHeight(stationConfig.getPlateHitboxHeight())
                .label(plateLabel)
                .labelYOffset(stationConfig.getLabelYOffset())
                .onPlayerCollision((bukkitPlayer, state, ignored) -> {
                    if (state != CollisionState.JOIN) {
                        return;
                    }

                    NewYearPlayer player = bukkitPlayer.getBungeePlayer();
                    if (player != null) {
                        recycler.deposit(player, station, stationConfig.getResourceLevel());
                    }
                })
                .build();

        Wada.get().getTycoonPlateManager().add(plate);
        recycler.registerBar(station, bar);
    }
}