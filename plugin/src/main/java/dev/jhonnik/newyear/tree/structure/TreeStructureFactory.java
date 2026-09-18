package dev.jhonnik.newyear.tree.structure;

import dev.matswuuu.world.WorldPoint;
import dev.matswuuu.world.zone.Cube;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.List;

public class TreeStructureFactory {

    @SuppressWarnings("deprecation")
    public TreeStructure create(Cube cube, WorldPoint sourcePoint) {
        Location origin = sourcePoint.getAdjustedLocation();

        int originX = origin.getBlockX();
        int originY = origin.getBlockY();
        int originZ = origin.getBlockZ();

        List<TreeStructureBlock> blocks = new ArrayList<>();

        for (Block block : cube.getBlocks()) {
            if (block.getType() == Material.AIR) {
                continue;
            }

            blocks.add(new TreeStructureBlock(
                    block.getX() - originX,
                    block.getY() - originY,
                    block.getZ() - originZ,
                    block.getTypeId(),
                    block.getData()
            ));
        }

        if (blocks.isEmpty()) {
            throw new IllegalArgumentException(
                    "Tree cube '" + cube.getName() + "' contains no blocks"
            );
        }

        return new TreeStructure(cube.getName(), blocks);
    }
}
