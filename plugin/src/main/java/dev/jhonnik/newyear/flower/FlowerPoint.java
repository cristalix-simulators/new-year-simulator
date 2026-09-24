package dev.jhonnik.newyear.flower;

import org.bukkit.block.Block;

import java.util.UUID;


public record FlowerPoint(
        FlowerPosition position,
        String worldName,
        UUID worldId,
        int level,
        int x,
        int y,
        int z
) {

    public static FlowerPoint from(String worldName, Block block, int level) {
        return new FlowerPoint(
                FlowerPosition.from(block),
                worldName,
                block.getWorld().getUID(),
                level,
                block.getX(),
                block.getY(),
                block.getZ()
        );
    }
}
