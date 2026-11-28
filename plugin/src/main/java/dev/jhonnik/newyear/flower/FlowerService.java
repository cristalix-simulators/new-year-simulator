package dev.jhonnik.newyear.flower;

import dev.jhonnik.newyear.artifact.ArtifactService;
import dev.jhonnik.newyear.NewYearStat;
import dev.jhonnik.newyear.flower.config.FlowerConfig;
import dev.jhonnik.newyear.flower.config.FlowerDefinition;
import dev.jhonnik.newyear.flower.config.FlowerSpawnPointDefinition;
import dev.jhonnik.newyear.flower.tool.FlowerToolStatsService;
import dev.jhonnik.newyear.flower.visual.FlowerVisualObject;
import dev.jhonnik.newyear.player.NewYearPlayer;
import dev.jhonnik.newyear.player.NewYearPlayerService;
import dev.jhonnik.newyear.cat.CatPayload;
import dev.jhonnik.newyear.resource.ResourcePickupPayload;
import dev.jhonnik.newyear.snowflake.SnowflakeService;
import dev.jhonnik.newyear.stat.NewYearStatService;
import dev.matswuuu.config.ConfigSupplier;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.game.GameObjectService;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.WeightedRandomPicker;
import dev.matswuuu.simulator.rare.Rarity;
import dev.jhonnik.newyear.flower.donate.FlowerLuckDonateProcessor;
import dev.jhonnik.newyear.nature.donate.NatureRespawnDonateProcessor;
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


    private final Map<FlowerPosition, FlowerPoint> points;

    private final SimulatorWorldService worldService;
    private final ConfigSupplier<FlowerConfig> flowerConfig;
    private final GameObjectService gameObjectService;
    private final NewYearPlayerService playerService;
    private final VisualObjectService visualObjectService;
    private final FlowerToolStatsService flowerToolStatsService;
    private final SnowflakeService snowflakeService;
    private final NewYearStatService newYearStatService;
    private final ArtifactService artifactService;
    private final MessageService messageService;

    private WeightedRandomPicker<FlowerDefinition> flowerPicker;
    private WeightedRandomPicker<FlowerDefinition> luckyFlowerPicker;

    public FlowerService(
            SimulatorWorldService worldService,
            ConfigSupplier<FlowerConfig> flowerConfig,
            GameObjectService gameObjectService,
            NewYearPlayerService playerService,
            VisualObjectService visualObjectService,
            FlowerToolStatsService flowerToolStatsService,
            SnowflakeService snowflakeService,
            NewYearStatService newYearStatService,
            MessageService messageService,
            ArtifactService artifactService
    ) {
        this.artifactService = artifactService;
        this.worldService = worldService;
        this.messageService = messageService;
        this.flowerConfig = flowerConfig;
        this.gameObjectService = gameObjectService;
        this.playerService = playerService;
        this.visualObjectService = visualObjectService;
        this.flowerToolStatsService = flowerToolStatsService;
        this.snowflakeService = snowflakeService;
        this.newYearStatService = newYearStatService;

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
        FlowerConfig config = flowerConfig.get();
        luckyFlowerPicker = new WeightedRandomPicker<>(config.getFlowers(), definition ->
                definition.getSpawnWeight() * (definition.getRarity() == Rarity.COMMON
                        ? 1.0 : config.getRareFlowerLuckMultiplier()));
    }

    public FlowerDefinition pickRandomDefinition(NewYearPlayer player) {
        return (player.hasPerk(FlowerLuckDonateProcessor.ID) ? luckyFlowerPicker : flowerPicker).pick();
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
            SpawnedFlower flower = createFlower(simulatorPlayer, point);

            flowers.put(point.position(), flower);
            visualObjects.add(flower.getVisualObject());
        }

        visualObjectService.addVisualObjects(visualObjects);
    }

    private SpawnedFlower createFlower(NewYearPlayer player, FlowerPoint point) {
        UUID playerId = player.getId();
        FlowerDefinition definition = pickRandomDefinition(player);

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

        FlowerVisualObject visualObject = new FlowerVisualObject(location, definition);

        visualObject.setLevel(point.level());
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
        return simulatorPlayer.getFlowers().values();
    }

    public Optional<SpawnedFlower> ensureGuideFlower(NewYearPlayer player, String name) {
        Location playerLocation = player.getPlayer().getLocation();
        List<SpawnedFlower> available = getFlowers(player).stream()
                .filter(flower -> flower.getPoint().worldId().equals(playerLocation.getWorld().getUID()))
                .filter(flower -> flower.getPoint().level() == 1)
                .sorted(Comparator.comparingDouble(flower ->
                        flower.getVisualObject().getLocation().distanceSquared(playerLocation)))
                .toList();
        Optional<SpawnedFlower> existing = available.stream()
                .filter(SpawnedFlower::isSpawned)
                .filter(flower -> name.equals(flower.getDefinition().getName()))
                .findFirst();
        if (existing.isPresent() || available.isEmpty()) return existing;

        FlowerDefinition definition = flowerConfig.get().getFlowers().stream()
                .filter(flower -> name.equals(flower.getName()))
                .findFirst().orElseThrow(() -> new IllegalArgumentException("Unknown guide flower: " + name));
        SpawnedFlower flower = available.getFirst();
        flower.setDefinition(definition);
        flower.setSpawned(true);
        flower.setRespawnAt(0);
        flower.getVisualObject().setDefinition(definition);
        visualObjectService.updateViewers(player, List.of(flower.getVisualObject()));
        visualObjectService.addViewers(player, flower.getVisualObject());
        return Optional.of(flower);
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

    public void collectFlower(NewYearPlayer player, SpawnedFlower flower) {
        collectFlower(player, flower, 1, 1.0, false);
    }

    public void collectFlower(
            NewYearPlayer simulatorPlayer,
            SpawnedFlower spawnedFlower,
            int quantityMultiplier,
            double snowflakeMultiplier,
            boolean blooming
    ) {
        if (!spawnedFlower.isSpawned()) {
            return;
        }

        if (!spawnedFlower.isDestroyed()) {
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

        simulatorPlayer.incrementStatistic(CatPayload.FLOWERS_STAT, new BigNumber(amount));

        messageService.send(
                bukkitPlayer,
                ResourcePickupPayload.CHANNEL,
                new ResourcePickupPayload(
                        "flower:" + flower.getName() + ":" + flower.getLevel(), flower, amount, snowflakeAmount,
                        simulatorPlayer.getStatistic(CatPayload.FLOWERS_STAT).toLong()
                )
        );

        despawnFlower(simulatorPlayer, spawnedFlower);
        artifactService.tryDropFromFlower(simulatorPlayer, spawnedFlower.getDefinition().getRarity(), blooming);
    }

    private void despawnFlower(NewYearPlayer simulatorPlayer, SpawnedFlower flower) {
        flower.setSpawned(false);

        flower.setRespawnAt(
                System.currentTimeMillis() + NatureRespawnDonateProcessor.getRespawnMillis(
                        simulatorPlayer, flowerConfig.get().getRespawnInterval().toMillis())
        );

        flower.resetHealth();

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
        FlowerDefinition definition = pickRandomDefinition(simulatorPlayer);

        flower.setDefinition(definition);
        flower.setSpawned(true);
        flower.setRespawnAt(0);
        flower.resetHealth();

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
                flower.resetHealth();
                flower.setRespawnAt(0);
            } else {
                respawnFlower(player, flower);
            }
        }

        refreshFlowerVisuals(player);
    }
}
