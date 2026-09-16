package dev.jhonnik.newyear.tree;

public record TreeHitResult(
        int removedDurability,
        int durability,
        int maxDurability,
        boolean destroyed
) {

    public static TreeHitResult ignored(int durability, int maxDurability) {
        return new TreeHitResult(0, durability, maxDurability, false);
    }

    public boolean wasApplied() {
        return removedDurability > 0;
    }
}
