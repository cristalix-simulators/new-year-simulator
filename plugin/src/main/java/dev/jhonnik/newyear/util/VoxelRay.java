package dev.jhonnik.newyear.util;

import lombok.Getter;

/**
 * Walks the blocks a ray goes through, every one of them once and in order (Amanatides and Woo).
 *
 * <p>Call {@link #next()} before reading the first block. The direction must have the length of one, so that the
 * distances are in blocks.
 */
public final class VoxelRay {

    private final double maxDistance;
    private final int stepX;
    private final int stepY;
    private final int stepZ;
    private final double deltaX;
    private final double deltaY;
    private final double deltaZ;
    private double borderX;
    private double borderY;
    private double borderZ;
    private boolean started;

    @Getter
    private int x;
    @Getter
    private int y;
    @Getter
    private int z;
    /**
     * The distance at which the ray enters the current block.
     */
    @Getter
    private double entry;
    /**
     * The distance at which the ray leaves the current block, at most the length of the ray.
     */
    @Getter
    private double exit;

    public VoxelRay(double originX, double originY, double originZ,
                    double directionX, double directionY, double directionZ,
                    double maxDistance) {
        this.maxDistance = maxDistance;
        this.x = (int) Math.floor(originX);
        this.y = (int) Math.floor(originY);
        this.z = (int) Math.floor(originZ);
        this.stepX = (int) Math.signum(directionX);
        this.stepY = (int) Math.signum(directionY);
        this.stepZ = (int) Math.signum(directionZ);
        this.deltaX = delta(directionX);
        this.deltaY = delta(directionY);
        this.deltaZ = delta(directionZ);
        this.borderX = border(originX, x, directionX);
        this.borderY = border(originY, y, directionY);
        this.borderZ = border(originZ, z, directionZ);
    }

    public boolean next() {
        if (!started) {
            started = true;
        } else {
            if (exit >= maxDistance) {
                return false;
            }
            if (borderX <= borderY && borderX <= borderZ) {
                x += stepX;
                entry = borderX;
                borderX += deltaX;
            } else if (borderY <= borderZ) {
                y += stepY;
                entry = borderY;
                borderY += deltaY;
            } else {
                z += stepZ;
                entry = borderZ;
                borderZ += deltaZ;
            }
        }
        exit = Math.min(maxDistance, Math.min(borderX, Math.min(borderY, borderZ)));
        return true;
    }

    private static double delta(double direction) {
        return direction == 0 ? Double.POSITIVE_INFINITY : 1 / Math.abs(direction);
    }

    private static double border(double origin, int block, double direction) {
        if (direction == 0) {
            return Double.POSITIVE_INFINITY;
        }
        return (direction > 0 ? block + 1 - origin : origin - block) / Math.abs(direction);
    }

}
