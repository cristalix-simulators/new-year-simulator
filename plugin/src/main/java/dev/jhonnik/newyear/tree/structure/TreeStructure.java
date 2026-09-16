package dev.jhonnik.newyear.tree.structure;

import dev.matswuuu.simulator.world.CustomBlockData;
import dev.matswuuu.world.WorldPoint;
import org.bukkit.Location;

import java.util.List;

public record TreeStructure(
        String name,
        List<TreeStructureBlock> blocks
) {

    public TreeStructure {
        blocks = List.copyOf(blocks);
    }

    public List<CustomBlockData> placeAt(WorldPoint point) {
        Location origin = point.getAdjustedLocation();

        int originX = origin.getBlockX();
        int originY = origin.getBlockY();
        int originZ = origin.getBlockZ();

        return blocks.stream()
                .map(block -> block.place(originX, originY, originZ))
                .toList();
    }
}
