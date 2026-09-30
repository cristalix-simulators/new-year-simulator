package dev.jhonnik.newyear.elf;

import dev.jhonnik.newyear.flower.SpawnedFlower;
import dev.jhonnik.newyear.tree.Tree;
import org.bukkit.Location;

public record ElfWorkTarget(
        ElfSection section,
        String resourceName,
        Location objectLocation,
        SpawnedFlower flower,
        Tree tree
) {
}