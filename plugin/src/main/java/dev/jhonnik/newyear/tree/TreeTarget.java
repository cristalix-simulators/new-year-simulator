package dev.jhonnik.newyear.tree;

import java.util.UUID;

public record TreeTarget(
        UUID worldId,
        long blockKey,
        Tree tree,
        TreeRayIntersection.Hit surface,
        boolean trunk
) {
}
