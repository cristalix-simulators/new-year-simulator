package dev.jhonnik.newyear.gift.delivery;

public final class GiftThrowMath {

    private GiftThrowMath() {
    }

    public static double charge(double heldTicks, int chargeTicks) {
        if (!Double.isFinite(heldTicks) || chargeTicks <= 0) {
            return 0;
        }

        return clamp01(heldTicks / chargeTicks);
    }

    public static double speed(double charge, double minSpeed, double maxSpeed) {
        return minSpeed + (maxSpeed - minSpeed) * clamp01(charge);
    }

    public static double position(double origin, double velocity, double ticks) {
        return origin + velocity * ticks;
    }

    public static double positionY(
            double origin,
            double velocityY,
            double gravity,
            double ticks
    ) {
        return origin + velocityY * ticks - 0.5 * gravity * ticks * ticks;
    }

    public static double descendingCrossingTime(
            double originY,
            double velocityY,
            double gravity,
            double planeY
    ) {
        if (!Double.isFinite(originY)
                || !Double.isFinite(velocityY)
                || !Double.isFinite(gravity)
                || !Double.isFinite(planeY)
                || gravity <= 0) {
            return Double.NaN;
        }

        double discriminant = velocityY * velocityY + 2.0 * gravity * (originY - planeY);

        if (discriminant <= 0) {
            return Double.NaN;
        }

        double ticks = (velocityY + Math.sqrt(discriminant)) / gravity;

        return ticks > 0 && Double.isFinite(ticks) ? ticks : Double.NaN;
    }

    public static double horizontalDistanceSquared(
            double x,
            double z,
            double centerX,
            double centerZ
    ) {
        double dx = x - centerX;
        double dz = z - centerZ;

        return dx * dx + dz * dz;
    }

    public static double[] launchVelocity(
            double directionX,
            double directionY,
            double directionZ,
            double speed
    ) {
        double length = Math.sqrt(
                directionX * directionX + directionY * directionY + directionZ * directionZ
        );

        if (!Double.isFinite(length) || length <= 0 || !Double.isFinite(speed) || speed <= 0) {
            return new double[]{0, 0, 0};
        }

        double x = directionX / length;
        double y = directionY / length + 0.16;
        double z = directionZ / length;

        double adjustedLength = Math.sqrt(x * x + y * y + z * z);

        return new double[]{
                x / adjustedLength * speed,
                y / adjustedLength * speed,
                z / adjustedLength * speed
        };
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value)) {
            return 0;
        }

        return Math.max(0, Math.min(1, value));
    }
}