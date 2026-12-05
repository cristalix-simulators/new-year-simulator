package dev.jhonnik.newyear.event.sumo;

import dev.jhonnik.newyear.event.sumo.config.SnowSumoConfig;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The arena map of the snow sumo: where the platform is and where players wait and watch. The map is built by hand,
 * with holes and buildings, and is never changed by the game. Every arena loads its own copy of it.
 */
@Slf4j
public class SnowSumoMap {

    private static final int GROUND_ATTEMPTS = 24;
    /**
     * Ground is looked for at most this many blocks above and below the standing level.
     */
    private static final int GROUND_REACH = 4;

    private final Location center;
    private final Location spawn;

    public SnowSumoMap(BaseWorld map, SnowSumoConfig config) {
        Location point = SimulatorWorldService.requireLocation(List.of(map), config.getCenterPoint());
        // The center is the middle of the block of the point: everything is counted from it.
        this.center = new Location(point.getWorld(), point.getBlockX() + 0.5, point.getY(), point.getBlockZ() + 0.5);
        this.spawn = map.getPoint(config.getSpawnPoint())
                .map(WorldPoint::getAdjustedLocation)
                .orElse(center);
        log.info("Snow sumo map is ready. center={}", center);
    }

    public Location getSpawn() {
        return spawn.clone();
    }

    /**
     * Somewhere around the spawn point, so the players do not stand in one spot.
     */
    public Location spawnAround(double spread) {
        Random random = ThreadLocalRandom.current();
        return spawn.clone().add((random.nextDouble() - 0.5) * 2 * spread, 0, (random.nextDouble() - 0.5) * 2 * spread);
    }

    /**
     * A random place to stand on, at most {@code radius} blocks from the center along the ground. Places closer to
     * the center come up more often. Holes are skipped.
     */
    public Optional<Location> randomGround(double radius) {
        Random random = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < GROUND_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = random.nextDouble() * radius;
            Optional<Location> ground = groundAt(center.getX() + Math.cos(angle) * distance,
                    center.getZ() + Math.sin(angle) * distance);
            if (ground.isPresent()) {
                return ground;
            }
        }
        return Optional.empty();
    }

    /**
     * The place to stand on in this column that is the closest to the standing level.
     */
    private Optional<Location> groundAt(double x, double z) {
        World world = center.getWorld();
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        for (int offset = 0; offset <= GROUND_REACH; offset++) {
            for (int y : new int[]{center.getBlockY() + offset, center.getBlockY() - offset}) {
                if (world.getBlockAt(blockX, y - 1, blockZ).getType().isSolid()
                        && !world.getBlockAt(blockX, y, blockZ).getType().isSolid()
                        && !world.getBlockAt(blockX, y + 1, blockZ).getType().isSolid()) {
                    return Optional.of(new Location(world, blockX + 0.5, y, blockZ + 0.5));
                }
            }
        }
        return Optional.empty();
    }

    public Location getCenter() {
        return center.clone();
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

}
