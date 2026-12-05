package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import lombok.extern.slf4j.Slf4j;
import net.minecraft.server.v1_12_R1.BlockSnow;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.craftbukkit.v1_12_R1.block.CraftBlock;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * The map of the hydra fight and its geometry. Places around the hydra are given in its own directions: to its left
 * and forward.
 */
@Slf4j
public class FrostHydraMap {

    /**
     * How far above and below the player spawn the floor of the arena is looked for.
     */
    private static final int FLOOR_UP = 8;
    private static final int FLOOR_DOWN = 8;
    private static final int STEP_UP = 1;
    private static final int STEP_DOWN = 3;
    private static final double SNOW_LAYER = 0.125;
    /**
     * A random place higher than this above the player spawn is the top of a wall, not the floor.
     */
    private static final double MAX_RISE = 2.5;
    /**
     * A wall protects who stands this close behind it.
     */
    static final double COVER_REACH = 4;
    private static final double COVER_START = 0.4;
    private static final double COVER_STEP = 0.25;
    private static final double CHEST_HEIGHT = 1.2;

    private final Location hydra;
    private final Location playerSpawn;
    private final List<Location> lanterns = new ArrayList<>();

    public FrostHydraMap(BaseWorld map, FrostHydraConfig config) {
        this.hydra = SimulatorWorldService.requireLocation(List.of(map), config.getHydraPoint());
        this.playerSpawn = SimulatorWorldService.requireLocation(List.of(map), config.getPlayerSpawnPoint());
        for (String point : config.getLanternPoints()) {
            lanterns.add(SimulatorWorldService.requireLocation(List.of(map), point));
        }
        log.info("Frost hydra arena is ready. hydra={}", hydra);
    }

    public Location getHydra() {
        return hydra.clone();
    }

    public Location getPlayerSpawn() {
        return playerSpawn.clone();
    }

    public List<Location> getLanterns() {
        return lanterns.stream().map(Location::clone).toList();
    }

    public Location spawnAround(double spread) {
        Random random = ThreadLocalRandom.current();
        return playerSpawn.clone()
                .add((random.nextDouble() - 0.5) * 2 * spread, 0, (random.nextDouble() - 0.5) * 2 * spread);
    }

    /**
     * Where something turned by this yaw looks, along the ground.
     */
    public static Vector forward(double yaw) {
        double radians = Math.toRadians(yaw);
        return new Vector(-Math.sin(radians), 0, Math.cos(radians));
    }

    public static Vector left(double yaw) {
        double radians = Math.toRadians(yaw);
        return new Vector(Math.cos(radians), 0, Math.sin(radians));
    }

    /**
     * A place given in the directions of the hydra turned by this yaw.
     */
    public Location relative(double yaw, double toLeft, double up, double toForward) {
        return hydra.clone()
                .add(left(yaw).multiply(toLeft))
                .add(forward(yaw).multiply(toForward))
                .add(0, up, 0);
    }

    /**
     * The height of the surface at this place, looked for around {@code near}, or {@code null} when there is none. The
     * floor of a map is rarely flat: hills, slabs and layers of snow count. Of several floors above each other, such as
     * the ground and a roof over it, the one closest to {@code near} is taken.
     */
    private static Double surface(World world, double x, double z, double near, int up, int down) {
        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);
        int base = (int) Math.floor(near);
        Double best = null;
        for (int y = base + up; y >= base - down; y--) {
            Block block = world.getBlockAt(blockX, y, blockZ);
            Material type = block.getType();
            double top;
            if (type == Material.SNOW) {
                int layers = ((CraftBlock) block).getData0().get(BlockSnow.LAYERS);
                top = y + layers * SNOW_LAYER;
            } else if (type.isSolid() && !world.getBlockAt(blockX, y + 1, blockZ).getType().isSolid()) {
                top = y + 1.0;
            } else {
                continue;
            }
            if (best == null || Math.abs(top - near) < Math.abs(best - near)) {
                best = top;
            }
        }
        return best;
    }

    /**
     * The same place on the floor of the arena.
     */
    public Location floor(Location location) {
        Location result = location.clone();
        Double y = surface(result.getWorld(), result.getX(), result.getZ(), playerSpawn.getY(), FLOOR_UP, FLOOR_DOWN);
        result.setY(y == null ? playerSpawn.getY() : y);
        return result;
    }

    /**
     * The standing place next to {@code from}, or {@code null} when there is a wall or a drop.
     */
    public Location step(Location from, double x, double z) {
        Double y = surface(from.getWorld(), x, z, from.getY(), STEP_UP + 1, STEP_DOWN);
        if (y == null || y - from.getY() > STEP_UP + SNOW_LAYER) {
            return null;
        }
        return new Location(from.getWorld(), x, y, z, from.getYaw(), 0);
    }

    /**
     * A random place of the floor at this distance from the hydra, at most {@code spread} degrees away from the yaw.
     */
    public Location randomPoint(double minDistance, double maxDistance, double yaw, double spread) {
        Random random = ThreadLocalRandom.current();
        for (int attempt = 0; attempt < 24; attempt++) {
            Vector way = forward(yaw + (random.nextDouble() * 2 - 1) * spread);
            double distance = minDistance + random.nextDouble() * Math.max(0, maxDistance - minDistance);
            double x = hydra.getX() + way.getX() * distance;
            double z = hydra.getZ() + way.getZ() * distance;
            Double y = surface(hydra.getWorld(), x, z, playerSpawn.getY(), FLOOR_UP, FLOOR_DOWN);
            if (y != null && y - playerSpawn.getY() <= MAX_RISE) {
                return new Location(hydra.getWorld(), x, y, z);
            }
        }
        return getPlayerSpawn();
    }

    /**
     * Where a line from {@code from} in the direction leaves the circle of the arena around the hydra.
     */
    public Location edge(Location from, Vector direction, double radius) {
        double ox = from.getX() - hydra.getX();
        double oz = from.getZ() - hydra.getZ();
        double along = ox * direction.getX() + oz * direction.getZ();
        double outside = ox * ox + oz * oz - radius * radius;
        double length = -along + Math.sqrt(Math.max(0, along * along - outside));
        return from.clone().add(direction.getX() * length, 0, direction.getZ() * length);
    }

    /**
     * Whether a wall stands between a player and the source of an attack: a solid block at the height of the chest, close
     * to the player on the way to the source.
     */
    public boolean covered(Location source, Location player) {
        double dx = source.getX() - player.getX();
        double dz = source.getZ() - player.getZ();
        double distance = Math.hypot(dx, dz);
        double reach = Math.min(COVER_REACH, distance);
        int y = (int) Math.floor(player.getY() + CHEST_HEIGHT);
        for (double along = COVER_START; along < reach; along += COVER_STEP) {
            int x = (int) Math.floor(player.getX() + dx / distance * along);
            int z = (int) Math.floor(player.getZ() + dz / distance * along);
            if (player.getWorld().getBlockAt(x, y, z).getType().isSolid()) {
                return true;
            }
        }
        return false;
    }

    public static double flatDistance(Location a, Location b) {
        return Math.hypot(a.getX() - b.getX(), a.getZ() - b.getZ());
    }

    /**
     * Distance along the ground from a place to the segment.
     */
    public static double lineDistance(Location point, Location from, Location to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        double length = dx * dx + dz * dz;
        double part = length == 0 ? 0
                : Math.clamp(((point.getX() - from.getX()) * dx + (point.getZ() - from.getZ()) * dz) / length, 0, 1);
        return Math.hypot(point.getX() - from.getX() - dx * part, point.getZ() - from.getZ() - dz * part);
    }

}
