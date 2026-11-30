package dev.jhonnik.newyear.abuse.event.sumo;

import dev.matswuuu.simulator.world.GameWorld;
import dev.matswuuu.simulator.world.SimulatorWorld;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.simulator.world.config.MapProperties;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import ru.cristalix.core.map.IMapService;
import ru.cristalix.core.map.MapListDataItem;
import ru.cristalix.core.map.MapVersion;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The arena map of the snow sumo: where the platform is, where players wait and watch, and the platform itself,
 * which shrinks during a round and is put back afterwards.
 */
@Slf4j
public class SnowSumoArena {

    private static final int RADIUS_DIRECTIONS = 32;
    private static final double RADIUS_STEP = 0.5;
    private static final double RADIUS_LIMIT = 200;

    private final List<BlockState> removedBlocks = new ArrayList<>();

    @Getter
    private boolean available;
    private Location center;
    private Location spawn;
    /**
     * The core listeners need a world for every player, and a player in a map that is not one of the game worlds
     * would have none. This one is never registered anywhere and never sends the player back (the lowest possible
     * teleport height).
     */
    @Getter
    private SimulatorWorld simulatorWorld;

    /**
     * Loads the map. The map is loaded directly from the map service and not through the world loader of the core:
     * a second world loader would add a second global block packet handler for one small map. A missing map or point
     * never keeps the server from starting, the arena is just unavailable then.
     */
    public void load(SnowSumoConfig config, IMapService mapService) {
        if (!config.isEnabled()) {
            log.info("Snow sumo is disabled.");
            return;
        }

        try {
            BaseWorld map = loadMap(mapService, config.getWorld().getMap());
            World world = map.getWorld();
            long constantTime = config.getWorld().getConstantTime();
            if (constantTime != GameWorld.NO_CONSTANT_TIME) {
                world.setGameRuleValue("doDaylightCycle", "false");
                world.setTime(constantTime);
            }

            this.center = SimulatorWorldService.requireLocation(List.of(map), config.getCenterPoint());
            this.spawn = map.getPoint(config.getSpawnPoint())
                    .map(WorldPoint::getAdjustedLocation)
                    .orElse(center);
            this.simulatorWorld = SimulatorWorld.builder()
                    .id(config.getArenaId())
                    .displayName(config.getArenaId())
                    .map(map)
                    .teleportY(Integer.MIN_VALUE)
                    .requirements(Set.of())
                    .build();
            this.available = true;
            log.info("Snow sumo is ready. center={}", center);
        } catch (Exception e) {
            log.error("Snow sumo arena is not available, check the map and the points.", e);
        }
    }

    private static BaseWorld loadMap(IMapService mapService, MapProperties map) {
        MapListDataItem item = mapService.getAllMapsByGameTypeAndMapName(map.getGroup(), map.getName())
                .orElseThrow(() -> new IllegalStateException("No map found for %s:%s".formatted(map.getGroup(), map.getName())));
        List<MapVersion> versions = item.getVersions();
        int version = map.getVersion();
        if (versions.isEmpty() || versions.size() < version) {
            throw new IllegalStateException("No map revision %d found for %s:%s".formatted(version, map.getGroup(), map.getName()));
        }

        MapVersion mapVersion = version == MapProperties.LATEST_VERSION ? versions.getLast() : versions.get(version);
        return BaseWorld.load(mapService, mapVersion).join();
    }

    /**
     * Somewhere around the spawn point, so the players do not stand in one spot.
     */
    public Location spawnAround(double spread) {
        Random random = ThreadLocalRandom.current();
        return spawn.clone().add((random.nextDouble() - 0.5) * 2 * spread, 0, (random.nextDouble() - 0.5) * 2 * spread);
    }

    public Location spectatorLocation(double height) {
        return center.clone().add(0, height, 0);
    }

    /**
     * Below this height a player has fallen off.
     */
    public double fallLimit(double depth) {
        return center.getY() - depth;
    }

    /**
     * Measures the platform: walks away from the center in all directions along the platform level and takes the
     * farthest distance at which there still is a block.
     */
    public double measureRadius() {
        World world = center.getWorld();
        int y = center.getBlockY() - 1;
        double farthest = 0;
        for (int i = 0; i < RADIUS_DIRECTIONS; i++) {
            double angle = Math.PI * 2 * i / RADIUS_DIRECTIONS;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            double distance = 0;
            while (distance < RADIUS_LIMIT
                    && world.getBlockAt((int) Math.floor(center.getX() + dx * distance), y,
                    (int) Math.floor(center.getZ() + dz * distance)).getType() != Material.AIR) {
                distance += RADIUS_STEP;
            }
            farthest = Math.max(farthest, distance);
        }
        log.info("Snow sumo radius measured. radius={}", farthest);
        return farthest;
    }

    /**
     * Removes the ring of the platform between the two radii and remembers every removed block.
     *
     * @param depth  thickness of the platform below the standing level
     * @param height blocks above the standing level that are removed too
     */
    public void removeRing(double oldRadius, double newRadius, int depth, int height) {
        World world = center.getWorld();
        int reach = (int) Math.ceil(oldRadius);
        int minY = center.getBlockY() - depth;
        int maxY = center.getBlockY() - 1 + height;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double distance = Math.hypot(x + 0.5, z + 0.5);
                if (distance < newRadius || distance >= oldRadius) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    Block block = world.getBlockAt(center.getBlockX() + x, y, center.getBlockZ() + z);
                    if (block.getType() != Material.AIR) {
                        removedBlocks.add(block.getState());
                        block.setType(Material.AIR);
                    }
                }
            }
        }
    }

    /**
     * Puts back every removed block, so the next round starts on a whole platform.
     */
    public void restorePlatform() {
        for (BlockState state : removedBlocks) {
            state.update(true, false);
        }
        removedBlocks.clear();
    }

}
