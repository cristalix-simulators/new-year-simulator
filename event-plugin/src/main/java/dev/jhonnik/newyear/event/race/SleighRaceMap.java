package dev.jhonnik.newyear.event.race;

import dev.jhonnik.newyear.event.race.config.RaceConfig;
import dev.matswuuu.simulator.world.SimulatorWorldService;
import dev.matswuuu.world.BaseWorld;
import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.zone.WorldZone;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import ru.cristalix.core.math.V3;

import java.util.List;

/**
 * The arena map of the race: the flight area and the start grid on the platform. Every arena loads its own copy of the map.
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

    public SleighRaceMap(BaseWorld map, RaceConfig config) {
        WorldZone flightZone = SimulatorWorldService.requireZone(List.of(map), config.getArenaZone());
        V3 min = flightZone.getMinVector();
        V3 max = flightZone.getMaxVector();
        this.bounds = new double[]{min.getX(), max.getX(), min.getY(), max.getY(), min.getZ(), max.getZ()};
        this.spawn = SimulatorWorldService.requireLocation(List.of(map), config.getSpawnPoint());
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

}
