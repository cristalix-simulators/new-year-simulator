package dev.jhonnik.newyear.flower;

import org.bukkit.block.Block;

import java.util.UUID;

public record FlowerPosition(UUID worldId, long blockKey) {

    public static FlowerPosition from(Block block) {
        return new FlowerPosition(block.getWorld().getUID(), block.getBlockKey());
    }
}
