package dev.jhonnik.newyear.tree;

import java.util.UUID;

public record TreeBlockKey(
        UUID worldId,
        long blockKey
) {
}
