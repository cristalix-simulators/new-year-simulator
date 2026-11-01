package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.flower.config.FlowerConfig;
import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.jhonnik.newyear.flower.config.FlowerSpawnPointDefinition;
import dev.jhonnik.newyear.flower.tool.FlowerToolStatsService;
import dev.jhonnik.newyear.flower.visual.FlowerVisualObject;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.resource.ResourcePickupPayload;
import dev.jhonnik.newyear.snowflake.SnowflakeService;
import dev.jhonnik.newyear.sound.NewYearSoundService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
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

import java.util.*;

@Slf4j
public class FlowerService {

    private final NewYearSoundService sounds;

    private final Map<FlowerPosition, FlowerPoint> points;
    private final Map<UUID, Double> visualHarvestMultipliers = new HashMap<>();

    private final SimulatorWorldService worldService;
    private final ConfigSupplier<FlowerConfig> flowerConfig;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final VisualObjectService visualObjectService;
    private final FlowerToolStatsService flowerToolStatsService;
    private final SnowflakeService snowflakeService;
    private final NewYearStatService newYearStatService;
    private final MessageService messageService;

    private WeightedRandomPicker<FlowerDefinition> flowerPicker;

    public FlowerService(
            SimulatorWorldService worldService,
            ConfigSupplier<FlowerConfig> flowerConfig,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            VisualObjectService visualObjectService,
            FlowerToolStatsService flowerToolStatsService,
            SnowflakeService snowflakeService,
            NewYearStatService newYearStatService,
            NewYearSoundService sounds,
            MessageService messageService
    ) {
        this.worldService = worldService;
        this.messageService = messageService;
        this.flowerConfig = flowerConfig;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.visualObjectService = visualObjectService;
        this.flowerToolStatsService = flowerToolStatsService;
        this.snowflakeService = snowflakeService;
        this.newYearStatService = newYearStatService;
        this.sounds = sounds;

        this.points = new HashMap<>();

        flowerConfig.onReload(ignored -> rebuildPicker());

        initialize();
    }

    private void initialize() {
        FlowerConfig config = flowerConfig.get();

        rebuildPicker();

        for (FlowerSpawnPointDefinition definition : config.getSpawnPoints()) {
            registerPoints(definition.getName(), definition.getLevel());
        }
    }

    private void rebuildPicker() {
        flowerPicker = new WeightedRandomPicker<>(
                flowerConfig.get().getFlowers(),
                FlowerDefinition::getSpawnWeight
        );
    }

    public FlowerDefinition pickRandomDefinition() {
        return flowerPicker.pick();
    }

    public boolean isConfiguredFlower(String name) {
        return name != null && flowerConfig.get().getFlowers().stream()
                .anyMatch(definition -> name.equals(definition.getName()));
    }

    public List<String> getConfiguredFlowerNames() {
        return flowerConfig.get().getFlowers().stream()
                .map(FlowerDefinition::getName)
                .toList();
    }

    private void registerPoints(String pointName, int level) {
        for (SimulatorWorld world : worldService.getWorlds()) {
            BaseWorld map = world.getMap();
            Collection<WorldPoint> worldPoints = map.getPoints(pointName);

            for (WorldPoint worldPoint : worldPoints) {
                registerPoint(world.getId(), worldPoint, level);
            }

            log.info(
                    "Registered flower points. world={}, count={}",
                    world.getId(),
                    worldPoints.size()
            );
        }
    }

    private void registerPoint(String worldName, WorldPoint worldPoint, int level) {
        Block block = worldPoint.getBlock();
        FlowerPoint flowerPoint = FlowerPoint.from(worldName, block, level);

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
        Map<FlowerPosition, SpawnedFlower> flowers = simulatorPlayer.getFlowers();
        Collection<FlowerVisualObject> visualObjects = new ArrayList<>();

        for (FlowerPoint point : points.values()) {
            SpawnedFlower flower = createFlower(simulatorPlayer.getId(), point);

            flowers.put(point.position(), flower);
            visualObjects.add(flower.getVisualObject());
        }

        visualObjectService.addVisualObjects(visualObjects);
    }

    private SpawnedFlower createFlower(UUID playerId, FlowerPoint point) {
        FlowerDefinition definition = flowerPicker.pick();

        World world = Bukkit.getWorld(point.worldId());

        if (world == null) {
            throw new IllegalStateException("Flower world is not loaded: " + point.worldName());
        }

        Location location = new Location(
                world,
                point.x() + 0.5,
                point.y(),
                point.z() + 0.5
        );

        FlowerVisualObject visualObject = new FlowerVisualObject(location, definition, flowerToolStatsService);

        visualObject.setLevel(point.level());
        visualObject.setWhoCanView(Collections.singleton(playerId));
        visualObject.setVisibleWhenEmpty(false);

        SpawnedFlower flower = new SpawnedFlower(point, visualObject);

        flower.setDefinition(definition);
        flower.setSpawned(true);

        return flower;
    }

    public void tickHarvestSpeedVisuals() {
        Set<UUID> onlinePlayerIds = new HashSet<>();

        for (Player bukkitPlayer : Bukkit.getOnlinePlayers()) {
            NewYearPlayer player = bukkitPlayer.getBungeePlayer();

            if (player == null) {
                continue;
            }

            UUID playerId = player.getId();
            onlinePlayerIds.add(playerId);

            if (player.getFlowers().isEmpty()) {
                visualHarvestMultipliers.remove(playerId);
                continue;
            }

            double multiplier = newYearStatService.getMultiplierAsDouble(player, NewYearStat.HARVEST_SPEED);

            Double previous = visualHarvestMultipliers.put(playerId, multiplier);

            if (previous == null || Double.compare(previous, multiplier) != 0) {
                refreshFlowerVisuals(player);
            }
        }

        visualHarvestMultipliers.keySet().retainAll(onlinePlayerIds);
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
        return simulatorPlayer.getFlowers().values();
    }

    public void refreshFlowerVisuals(NewYearPlayer player) {
        Collection<FlowerVisualObject> visualObjects = getFlowers(player).stream()
                .filter(SpawnedFlower::isSpawned)
                .map(SpawnedFlower::getVisualObject)
                .toList();

        if (visualObjects.isEmpty()) {
            return;
        }

        visualObjectService.updateViewers(player, visualObjects);
    }

    public void completeHarvest(NewYearPlayer player, SpawnedFlower flower) {
        completeHarvest(player, flower, 1, 1.0);
    }

    public void completeHarvest(
            NewYearPlayer simulatorPlayer,
            SpawnedFlower spawnedFlower,
            int quantityMultiplier,
            double snowflakeMultiplier
    ) {
        if (!spawnedFlower.isSpawned()) {
            return;
        }

        if (!spawnedFlower.isHarvestCompleted()) {
            return;
        }

        Flower flower = gameObjectService.create(spawnedFlower.getDefinition());
        flower.setLevel(spawnedFlower.getPoint().level());

        int baseAmount = newYearStatService.applyDiscreteBonus(
                simulatorPlayer,
                1,
                NewYearStat.PRODUCTION_BONUS
        );
        int amount = flowerToolStatsService.shouldDoubleDrop(simulatorPlayer) ? baseAmount * 2 : baseAmount;
        amount *= quantityMultiplier;
        flower.setQuantity(flower.getQuantity().add(amount));

        boolean added = playerService.addItem(simulatorPlayer, flower);

        if (!added) {
            return;
        }

        Player bukkitPlayer = simulatorPlayer.getPlayer();

        if (bukkitPlayer != null && bukkitPlayer.isOnline()) {
            bukkitPlayer.playSound(
                    bukkitPlayer.getLocation(),
                    "minecraft:entity.sheep.shear",
                    1.0f,
                    1.0f
            );
        }

        BigNumber snowflakeAmount = snowflakeService.giveForFlower(
                simulatorPlayer,
                flower,
                flowerToolStatsService.getSnowflakeMultiplier(simulatorPlayer) * snowflakeMultiplier
        );

        messageService.send(
                bukkitPlayer,
                ResourcePickupPayload.CHANNEL,
                new ResourcePickupPayload(
                        "flower:" + flower.getName() + ":" + flower.getLevel(), flower, amount, snowflakeAmount
                )
        );

        despawnFlower(simulatorPlayer, spawnedFlower);
    }

    private void despawnFlower(NewYearPlayer simulatorPlayer, SpawnedFlower flower) {
        flower.setSpawned(false);

        flower.setRespawnAt(
                System.currentTimeMillis() + flowerConfig.get().getRespawnInterval().toMillis()
        );

        flower.resetHarvestProgress();

        visualObjectService.removeViewers(
                simulatorPlayer,
                flower.getVisualObject()
        );
    }

    public void tickRespawns() {
        long now = System.currentTimeMillis();

        for (Player player : Bukkit.getOnlinePlayers()) {
            NewYearPlayer simulatorPlayer = player.getBungeePlayer();

            if (simulatorPlayer == null) {
                continue;
            }

            for (SpawnedFlower flower : simulatorPlayer.getFlowers().values()) {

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
        visualObject.randomizeYaw();

        visualObjectService.addViewers(simulatorPlayer, visualObject);
    }

    public void destroy(NewYearPlayer simulatorPlayer) {
        Map<FlowerPosition, SpawnedFlower> flowers = simulatorPlayer.getFlowers();

        if (flowers.isEmpty()) {
            return;
        }

        Collection<FlowerVisualObject> visualObjects = flowers.values().stream()
                .map(SpawnedFlower::getVisualObject)
                .toList();

        visualObjectService.removeVisualObjects(visualObjects);
        flowers.clear();
    }

    public void resetForRebirth(NewYearPlayer player) {
        for (SpawnedFlower flower : player.getFlowers().values()) {
            if (flower.isSpawned()) {
                flower.resetHarvestProgress();
                flower.setRespawnAt(0);
                flower.getVisualObject().setHarvestProgress(0);
            } else {
                respawnFlower(player, flower);
            }
        }

        refreshFlowerVisuals(player);
    }
}
