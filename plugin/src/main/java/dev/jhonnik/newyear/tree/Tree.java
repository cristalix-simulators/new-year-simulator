package dev.jhonnik.newyear.tree;

import dev.jhonnik.newyear.tree.structure.TreePlacement;
import lombok.Getter;

import java.util.Objects;

@Getter
public class Tree {

    private final TreePlacement placement;
    private final int maxDurability;

    private int durability;
    private boolean spawned;
    private long respawnAt;

    public Tree(TreePlacement placement) {
        this.placement = Objects.requireNonNull(placement, "placement");
        this.maxDurability = placement.definition().getDurability();

        if (maxDurability <= 0) {
            throw new IllegalArgumentException("Tree durability must be positive");
        }

        this.durability = maxDurability;
        this.spawned = true;
    }

    public synchronized TreeHitResult hit(int strength, long now) {
        if (!spawned || strength <= 0) {
            return TreeHitResult.ignored(durability, maxDurability);
        }

        int removedDurability = Math.min(strength, durability);

        durability -= removedDurability;

        boolean destroyed = durability == 0;

        if (destroyed) {
            spawned = false;

            respawnAt = now + placement.definition().getRespawnInterval().toMillis();
        }

        return new TreeHitResult(
                removedDurability,
                durability,
                maxDurability,
                destroyed
        );
    }

    public synchronized boolean tryRespawn(long now) {
        if (spawned || respawnAt > now) {
            return false;
        }

        durability = maxDurability;
        spawned = true;
        respawnAt = 0;

        return true;
    }
}
