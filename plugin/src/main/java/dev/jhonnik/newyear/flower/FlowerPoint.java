package dev.jhonnik.newyear.flower;

import lombok.Getter;
import org.bukkit.block.Block;

import java.util.UUID;


public record FlowerPoint(
        FlowerPosition position,
        String worldName,
        UUID worldId,
        int x,
        int y,
        int z
) {

    public static FlowerPoint from(String worldName, Block block) {
        return new FlowerPoint(
                FlowerPosition.from(block),
                worldName,
                block.getWorld().getUID(),
                block.getX(),
                block.getY(),
                block.getZ()
        );
    }
}
