package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.flower.config.FlowerConfig;
import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.jhonnik.newyear.flower.visual.FlowerVisualObject;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.visual.VisualObjectService;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
public class FlowerService {

    private final Map<FlowerPosition, FlowerPoint> points;
    private final Map<UUID, Map<FlowerPosition, SpawnedFlower>> playerFlowers;

    private final SimulatorWorldService worldService;
    private final ConfigSupplier<FlowerConfig> flowerConfig;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final VisualObjectService visualObjectService;

    private WeightedRandomPicker<FlowerDefinition> flowerPicker;

    public FlowerService(
            SimulatorWorldService worldService,
            ConfigSupplier<FlowerConfig> flowerConfig,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            VisualObjectService visualObjectService
    ) {
        this.worldService = worldService;
        this.flowerConfig = flowerConfig;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.visualObjectService = visualObjectService;

        this.points = new HashMap<>();
        this.playerFlowers = new HashMap<>();

        initialize();
    }

    private void initialize() {
        FlowerConfig config = flowerConfig.get();

        flowerPicker = new WeightedRandomPicker<>(
                config.getFlowers(),
                FlowerDefinition::getSpawnWeight
        );

        registerPoints(config.getSpawnPoint());
    }

    private void registerPoints(String pointName) {
        for (SimulatorWorld world : worldService.getWorlds()) {
            BaseWorld map = world.getMap();
            Collection<WorldPoint> worldPoints = map.getPoints(pointName);

            for (WorldPoint worldPoint : worldPoints) {
                registerPoint(world.getId(), worldPoint);
            }

            log.info(
                    "Registered flower points. world={}, count={}",
                    world.getId(),
                    worldPoints.size()
            );
        }
    }

    private void registerPoint(String worldName, WorldPoint worldPoint) {
        Block block = worldPoint.getBlock();
        FlowerPoint flowerPoint = FlowerPoint.from(worldName, block);

        FlowerPoint previous = points.putIfAbsent(
                flowerPoint.position(),
                flowerPoint
        );

        if (previous != null) {
            log.warn(
                    "Duplicate flower point. world={}, blockKey={}",
                    worldName,
                    block.getBlockKey()
            );
        }
    }

    public void initializeFlowers(NewYearPlayer simulatorPlayer) {
        Map<FlowerPosition, SpawnedFlower> flowers = new HashMap<>();
        Collection<FlowerVisualObject> visualObjects = new ArrayList<>();

        for (FlowerPoint point : points.values()) {
            SpawnedFlower flower = createFlower(simulatorPlayer.getId(), point);

            flowers.put(point.position(), flower);
            visualObjects.add(flower.getVisualObject());
        }

        playerFlowers.put(simulatorPlayer.getId(), flowers);
        visualObjectService.addVisualObjects(visualObjects);
    }

    private SpawnedFlower createFlower(UUID playerId, FlowerPoint point) {
        FlowerDefinition definition = flowerPicker.pick();

        World world = Bukkit.getWorld(point.worldId());

        if (world == null) {
            throw new IllegalStateException(
                    "Flower world is not loaded: " + point.worldName()
            );
        }

        Location location = new Location(
                world,
                point.x() + 0.5,
                point.y(),
                point.z() + 0.5
        );

        FlowerVisualObject visualObject = new FlowerVisualObject(location, definition);

        visualObject.setWhoCanView(Collections.singleton(playerId));
        visualObject.setVisibleWhenEmpty(false);

        SpawnedFlower flower = new SpawnedFlower(point, visualObject);

        flower.setDefinition(definition);
        flower.setSpawned(true);

        return flower;
    }

    public void showFlowers(NewYearPlayer simulatorPlayer) {
        Collection<FlowerVisualObject> visualObjects = getFlowers(simulatorPlayer).stream()
                .filter(SpawnedFlower::isSpawned)
                .map(SpawnedFlower::getVisualObject)
                .toList();

        log.info(
                "Showing flowers. player={}, count={}, modsLoaded={}",
                simulatorPlayer.getPlayer().getName(),
                visualObjects.size(),
                simulatorPlayer.isModsLoaded()
        );

        visualObjectService.removeViewers(simulatorPlayer, visualObjects);
        visualObjectService.addViewers(simulatorPlayer, visualObjects);

        long viewingCount = visualObjects.stream()
                .filter(object ->
                        object.hasViewer(simulatorPlayer.getId()))
                .count();

        log.info(
                "Flower viewers added. player={}, viewing={}",
                simulatorPlayer.getPlayer().getName(),
                viewingCount
        );
    }

    public Optional<SpawnedFlower> getFlower(NewYearPlayer simulatorPlayer, UUID visualId) {
        return getFlowers(simulatorPlayer).stream()
                .filter(SpawnedFlower::isSpawned)
                .filter(flower -> flower.getVisualObject().getId().equals(visualId))
                .findFirst();
    }

    public Collection<SpawnedFlower> getFlowers(NewYearPlayer simulatorPlayer) {
        Map<FlowerPosition, SpawnedFlower> flowers = playerFlowers.get(simulatorPlayer.getId());

        if (flowers == null) {
            return Collections.emptyList();
        }

        return flowers.values();
    }

    public void completeHarvest(NewYearPlayer simulatorPlayer, SpawnedFlower spawnedFlower) {
        if (!spawnedFlower.isSpawned()) {
            return;
        }

        if (!spawnedFlower.isHarvestCompleted()) {
            return;
        }

        Flower flower = gameObjectService.create(spawnedFlower.getDefinition());
        flower.getQuantity().add(1);

        boolean added = playerService.addItem(simulatorPlayer, flower);

        if (!added) {
            return;
        }

        despawnFlower(simulatorPlayer, spawnedFlower);
    }

    private void despawnFlower(NewYearPlayer simulatorPlayer, SpawnedFlower flower) {
        flower.setSpawned(false);

        flower.setRespawnAt(
                System.currentTimeMillis()
                        + flowerConfig.get().getRespawnInterval().toMillis()
        );

        flower.resetHarvestProgress();

        visualObjectService.removeViewers(
                simulatorPlayer,
                flower.getVisualObject()
        );
    }

    public void tickRespawns() {
        long now = System.currentTimeMillis();

        for (Map.Entry<UUID, Map<FlowerPosition, SpawnedFlower>> entry : playerFlowers.entrySet()) {
            Player player = Bukkit.getPlayer(entry.getKey());

            if (player == null || !player.isOnline()) {
                continue;
            }

            NewYearPlayer simulatorPlayer = player.getBungeePlayer();

            for (SpawnedFlower flower : entry.getValue().values()) {
                if (flower.isSpawned()) {
                    continue;
                }

                if (flower.getRespawnAt() > now) {
                    continue;
                }

                respawnFlower(simulatorPlayer, flower);
            }
        }
    }

    private void respawnFlower(NewYearPlayer simulatorPlayer, SpawnedFlower flower) {
        FlowerDefinition definition = flowerPicker.pick();

        flower.setDefinition(definition);
        flower.setSpawned(true);
        flower.setRespawnAt(0);
        flower.resetHarvestProgress();

        FlowerVisualObject visualObject = flower.getVisualObject();
        visualObject.setDefinition(definition);

        visualObjectService.addViewers(simulatorPlayer, visualObject);
    }

    public void destroy(NewYearPlayer simulatorPlayer) {
        Map<FlowerPosition, SpawnedFlower> flowers = playerFlowers.remove(simulatorPlayer.getId());

        if (flowers == null) {
            return;
        }

        Collection<FlowerVisualObject> visualObjects = flowers.values().stream()
                .map(SpawnedFlower::getVisualObject)
                .toList();

        visualObjectService.removeVisualObjects(visualObjects);
    }
}