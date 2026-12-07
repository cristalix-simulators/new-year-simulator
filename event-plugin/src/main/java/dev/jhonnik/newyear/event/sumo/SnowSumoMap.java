package dev.jhonnik.newyear.event.sumo;

import dev.jhonnik.newyear.event.sumo.config.SnowSumoConfig;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.zone.WorldZone;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import ru.cristalix.core.math.V3;
import org.bukkit.World;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The arena map of the snow sumo: the zone of the play, where players wait and watch. The map is built by hand, with
 * holes and buildings, and is never changed by the game. Every arena loads its own copy of it.
 */
@Slf4j
public class SnowSumoMap {

    private static final int GROUND_ATTEMPTS = 24;

    private final Location center;
    private final Location spawn;
    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;
    private final double bottom;
    private final double halfSize;

    public SnowSumoMap(BaseWorld map, SnowSumoConfig config) {
        WorldZone zone = SimulatorWorldService.requireZone(List.of(map), config.getZone());
        V3 min = zone.getMinVector();
        V3 max = zone.getMaxVector();
        this.minX = min.getX();
        this.maxX = max.getX();
        this.minZ = min.getZ();
        this.maxZ = max.getZ();
        this.bottom = min.getY();
        this.halfSize = Math.max(maxX - minX, maxZ - minZ) / 2;
        this.spawn = map.getPoint(config.getSpawnPoint())
                .map(WorldPoint::getAdjustedLocation)
                .orElseThrow(() -> new IllegalStateException("No point found for %s".formatted(config.getSpawnPoint())));
        // The center is the middle of the zone, at the standing level of the spawn: everything is counted from it.
        this.center = new Location(spawn.getWorld(), (minX + maxX) / 2, spawn.getY(), (minZ + maxZ) / 2);
        log.info("Snow sumo map is ready. center={}, halfSize={}, bottom={}", center, halfSize, bottom);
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
     * A random block surface to stand on inside the zone, at most {@code radius} blocks from the center. Places closer
     * to the center come up more often. Holes and surfaces more than {@code reach} blocks above or below the
     * standing level are skipped.
     */
    public Optional<Location> randomGround(double radius, int reach) {
        Random random = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < GROUND_ATTEMPTS; attempt++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double distance = random.nextDouble() * radius;
            double x = center.getX() + Math.cos(angle) * distance;
            double z = center.getZ() + Math.sin(angle) * distance;
            if (x < minX || x > maxX || z < minZ || z > maxZ) {
                continue;
            }
            Optional<Location> ground = groundAt(x, z, reach);
            if (ground.isPresent()) {
                return ground;
            }
        }
        return Optional.empty();
    }

    /**
     * The place to stand on in this column that is the closest to the standing level.
     */
    private Optional<Location> groundAt(double x, double z, int reach) {
        World world = center.getWorld();
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        for (int offset = 0; offset <= reach; offset++) {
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
     * The distance from the center to a side of the square that covers the whole zone.
     */
    public double halfSize() {
        return halfSize;
    }

    /**
     * Below this height, the bottom of the zone, a player has fallen off.
     */
    public double fallLimit() {
        return bottom;
    }

}
