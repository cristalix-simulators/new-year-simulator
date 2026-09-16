package dev.jhonnik.newyear.tree.structure;

import dev.jhonnik.newyear.tree.config.TreeDefinition;
import dev.matswuuu.simulator.world.CustomBlockData;

import java.util.List;

public record TreePlacement(
        String worldName,
        TreePosition position,
        TreeDefinition definition,
        List<CustomBlockData> blocks
) {

    public TreePlacement {
        blocks = List.copyOf(blocks);
    }
}
