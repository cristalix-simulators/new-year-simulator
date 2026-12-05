package dev.jhonnik.newyear.event.hydra;

import org.bukkit.Location;

/**
 * Where the body of the hydra is turned. It follows what the hydra looks at, a few degrees a tick.
 */
final class HydraFacing {

    /**
     * The part of the remaining angle that is turned in a tick, so the turn slows down at the end.
     */
    private static final double SMOOTHING = 0.25;
    private static final double MIN_STEP = 0.7;

    private final Location pivot;
    private float yaw;

    HydraFacing(Location hydra) {
        this.pivot = hydra.clone();
        this.yaw = hydra.getYaw();
    }

    float yaw() {
        return yaw;
    }

    /**
     * The yaw at which a straight line forward from a mouth {@code side} blocks to the left of the middle goes through
     * the point.
     */
    float yawTo(Location point, double side) {
        double dx = point.getX() - pivot.getX();
        double dz = point.getZ() - pivot.getZ();
        double distance = Math.max(Math.hypot(dx, dz), Math.abs(side) + 1);
        return (float) (Math.toDegrees(Math.atan2(-dx, dz)) + Math.toDegrees(Math.asin(side / distance)));
    }

    void turn(float target, float maxStep) {
        double difference = ((target - yaw) % 360 + 540) % 360 - 180;
        double step = Math.min(maxStep, Math.max(MIN_STEP, Math.abs(difference) * SMOOTHING));
        yaw += (float) (Math.abs(difference) <= step ? difference : Math.signum(difference) * step);
    }

    void snap(float target) {
        yaw = target;
    }

}
