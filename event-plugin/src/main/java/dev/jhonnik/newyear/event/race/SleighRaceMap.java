package dev.jhonnik.newyear.event.race;

import dev.jhonnik.newyear.event.race.config.RaceConfig;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.zone.Polygon;
import dev.matswuuu.world.zone.WorldZone;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import ru.cristalix.core.math.V3;

import java.util.ArrayList;
import java.util.List;

/**
 * The arena map of the race: the flight area, the start grid on the platform and the platform itself, which
 * disappears when the race starts. Every arena loads its own copy of the map.
 */
@Slf4j
public class SleighRaceMap {

    /**
     * The flight area: {@code minX, maxX, minY, maxY, minZ, maxZ}.
     */
    @Getter
    private final double[] bounds;
    @Getter
    private final Location spawn;
    private final WorldZone platform;

    public SleighRaceMap(BaseWorld map, RaceConfig config) {
        WorldZone flightZone = SimulatorWorldService.requireZone(List.of(map), config.getArenaZone());
        V3 min = flightZone.getMinVector();
        V3 max = flightZone.getMaxVector();
        this.bounds = new double[]{min.getX(), max.getX(), min.getY(), max.getY(), min.getZ(), max.getZ()};
        this.spawn = SimulatorWorldService.requireLocation(List.of(map), config.getSpawnPoint());
        this.platform = SimulatorWorldService.requireZone(List.of(map), config.getStartZone());
        log.info("Sleigh race arena is ready. bounds={}, spawn={}", java.util.Arrays.toString(bounds), spawn);
    }

    /**
     * Where the player with this number stands: rows of {@code columns} players around the spawn point.
     */
    public Location spawnAt(int index, int columns, double spacing, float yaw) {
        int row = index / columns;
        int column = index % columns;
        double x = (column - (columns - 1) / 2.0) * spacing;
        double z = row * spacing;
        Location location = spawn.clone().add(x, 0, z);
        location.setYaw(yaw);
        location.setPitch(0);
        return location;
    }

    /**
     * Removes every block of the start platform. A block belongs to the platform when its middle is
     * inside the zone, a cube or a polygon, the same way the zone itself decides who is in it.
     */
    public void removePlatform() {
        int removed = 0;
        World world = spawn.getWorld();
        V3 min = platform.getMinVector();
        V3 max = platform.getMaxVector();
        for (int x = (int) Math.floor(min.getX()); x <= (int) Math.floor(max.getX()); x++) {
            for (int z = (int) Math.floor(min.getZ()); z <= (int) Math.floor(max.getZ()); z++) {
                for (int y = (int) Math.floor(min.getY()); y <= (int) Math.floor(max.getY()); y++) {
                    if (!insidePlatform(x + 0.5, y + 0.5, z + 0.5, min, max)) {
                        continue;
                    }
                    Block block = world.getBlockAt(x, y, z);
                    if (block.getType() != Material.AIR) {
                        block.setType(Material.AIR);
                        removed++;
                    }
                }
            }
        }
        log.info("Sleigh race platform removed. blocks={}", removed);
    }

    private boolean insidePlatform(double x, double y, double z, V3 min, V3 max) {
        boolean inBox = x >= min.getX() && x <= max.getX() && y >= min.getY() && y <= max.getY()
                && z >= min.getZ() && z <= max.getZ();
        return inBox && insideFlat(x, z);
    }

    /**
     * Whether the point is inside the zone seen from above. A polygon is checked by its outline, a cube or any other
     * zone by its box, which the caller has checked already.
     */
    private boolean insideFlat(double x, double z) {
        if (platform instanceof Polygon polygon) {
            List<V3> vertices = new ArrayList<>();
            for (V3 vertex : polygon.getVertexVectors()) {
                vertices.add(vertex);
            }
            boolean inside = false;
            for (int i = 0, j = vertices.size() - 1; i < vertices.size(); j = i++) {
                double xi = vertices.get(i).getX();
                double zi = vertices.get(i).getZ();
                double xj = vertices.get(j).getX();
                double zj = vertices.get(j).getZ();
                if ((zi > z) != (zj > z) && x < (xj - xi) * (z - zi) / (zj - zi) + xi) {
                    inside = !inside;
                }
            }
            return inside;
        }
        return true;
    }

}
