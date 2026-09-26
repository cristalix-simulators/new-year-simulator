package dev.jhonnik.newyear.gift.delivery;

import org.bukkit.Location;

public record Chimney(
        String id,
        String worldId,
        Location location,
        double markerOffsetY,
        double interactionSize
) {
}
