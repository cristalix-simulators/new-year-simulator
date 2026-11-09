package dev.jhonnik.newyear.santa;

import dev.jhonnik.newyear.santa.config.SantaFlightAreaDefinition;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.concurrent.ThreadLocalRandom;

public class SantaFlightArea {

    private static final int MAX_BLOCK_CHECKS_PER_TICK = 8192;
    private int remainingBlockChecks = MAX_BLOCK_CHECKS_PER_TICK;

    public void resetWorkBudget() {
        remainingBlockChecks = MAX_BLOCK_CHECKS_PER_TICK;
    }

    public boolean hasWorkBudget() {
        return remainingBlockChecks > 0;
    }

    private Material readBlock(int x, int y, int z) {
        if (!hasWorkBudget()) {
            return null;
        }
        remainingBlockChecks--;
        return world.getBlockAt(x, y, z).getType();
    }

    private final World world;
    private final SantaFlightAreaDefinition definition;

    private final double minX;
    private final double maxX;
    private final double minZ;
    private final double maxZ;

    public SantaFlightArea(SantaBag bag) {
        Location first = bag.getFirstCorner();
        Location second = bag.getSecondCorner();

        world = first.getWorld();
        definition = bag.getDefinition().getFlightArea();

        minX = Math.min(first.getX(), second.getX());
        maxX = Math.max(first.getX(), second.getX());
        minZ = Math.min(first.getZ(), second.getZ());
        maxZ = Math.max(first.getZ(), second.getZ());
    }

    public Location randomTarget() {
        ThreadLocalRandom random = ThreadLocalRandom.current();

        double x = random.nextDouble(minX, maxX);
        double z = random.nextDouble(minZ, maxZ);

        Location ground = findLanding(x, z);

        if (ground == null) {
            return null;
        }

        double height = between(definition.getMinHeightAboveGround(), definition.getMaxHeightAboveGround());

        Location target = ground.clone().add(0, height, 0);

        return isFlightPositionClear(target) ? target : null;
    }

    public Location findLanding(double x, double z) {
        if (x < minX || x > maxX || z < minZ || z > maxZ) {
            return null;
        }

        int blockX = (int) Math.floor(x);
        int blockZ = (int) Math.floor(z);

        if (!world.isChunkLoaded(blockX >> 4, blockZ >> 4)) {
            return null;
        }

        int top = Math.min(
                definition.getMaxGroundY(),
                world.getMaxHeight() - 3
        );

        for (int y = top; y >= definition.getMinGroundY(); y--) {
            Material material = readBlock(blockX, y, blockZ);

            if (material == null) {
                return null;
            }

            if (material == Material.AIR) {
                continue;
            }

            // Do not search through water, foliage or other obstacles.
            if (!material.isOccluding()) {
                return null;
            }

            if (readBlock(blockX, y + 1, blockZ)
                    != Material.AIR
                    || readBlock(blockX, y + 2, blockZ)
                    != Material.AIR) {
                return null;
            }

            return new Location(world, x, y + 1, z);
        }

        return null;
    }

    public boolean isPathClear(Location from, Location to) {
        double distance = from.distance(to);
        int steps = Math.max(1, (int) Math.ceil(distance * 2));

        for (int i = 0; i <= steps; i++) {
            double progress = (double) i / steps;

            Location point = new Location(
                    world,
                    from.getX() + (to.getX() - from.getX()) * progress,
                    from.getY() + (to.getY() - from.getY()) * progress,
                    from.getZ() + (to.getZ() - from.getZ()) * progress
            );

            if (!isFlightPositionClear(point)) {
                return false;
            }
        }

        return true;
    }

    public boolean isFallClear(Location from, Location landing) {
        return isAirPathClear(from, landing);
    }

    private boolean isAirPathClear(Location from, Location to) {
        int steps = Math.max(1, (int) Math.ceil(from.distance(to) * 2));

        for (int i = 0; i <= steps; i++) {
            double progress = (double) i / steps;

            double x = from.getX() + (to.getX() - from.getX()) * progress;
            double y = from.getY() + (to.getY() - from.getY()) * progress;
            double z = from.getZ() + (to.getZ() - from.getZ()) * progress;

            int blockX = (int) Math.floor(x);
            int blockY = (int) Math.floor(y);
            int blockZ = (int) Math.floor(z);

            if (blockY < 0 || blockY >= world.getMaxHeight()
                    || !world.isChunkLoaded(blockX >> 4, blockZ >> 4)
                    || readBlock(blockX, blockY, blockZ)
                    != Material.AIR) {
                return false;
            }
        }

        return true;
    }

    private boolean isFlightPositionClear(Location location) {
        int centerX = location.getBlockX();
        int centerY = location.getBlockY();
        int centerZ = location.getBlockZ();

        if (centerY < 1 || centerY >= world.getMaxHeight() - 1) {
            return false;
        }

        for (int x = centerX - 1; x <= centerX + 1; x++) {
            for (int z = centerZ - 1; z <= centerZ + 1; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    return false;
                }

                for (int y = centerY - 1; y <= centerY + 1; y++) {
                    if (readBlock(x, y, z) != Material.AIR) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    static double between(double min, double max) {
        return min == max ? min : ThreadLocalRandom.current().nextDouble(min, max);
    }
}
