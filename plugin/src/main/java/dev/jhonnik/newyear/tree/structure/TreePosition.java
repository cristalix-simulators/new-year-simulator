package dev.jhonnik.newyear.tree.structure;

import dev.matswuuu.world.WorldPoint;
import org.bukkit.Location;

import java.util.UUID;

public record TreePosition(
        UUID worldId,
        int x,
        int y,
        int z
) {

    public static TreePosition from(WorldPoint point) {
        Location location = point.getAdjustedLocation();

        return new TreePosition(
                location.getWorld().getUID(),
                location.getBlockX(),
                location.getBlockY(),
                location.getBlockZ()
        );
    }
}
