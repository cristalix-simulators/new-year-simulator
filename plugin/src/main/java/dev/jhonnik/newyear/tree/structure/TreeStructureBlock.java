package dev.jhonnik.newyear.tree.structure;

import dev.matswuuu.simulator.world.CustomBlockData;

public record TreeStructureBlock(
        int relativeX,
        int relativeY,
        int relativeZ,
        int typeId,
        byte data
) {

    public CustomBlockData place(int originX, int originY, int originZ) {
        return new CustomBlockData(
                originX + relativeX,
                originY + relativeY,
                originZ + relativeZ,
                typeId,
                data
        );
    }
}
