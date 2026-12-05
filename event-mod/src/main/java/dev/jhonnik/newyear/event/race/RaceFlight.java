package dev.jhonnik.newyear.event.race;

/**
 * The flight of a sleigh in the race, simulated on the client so it is smooth. It knows nothing about the screen.
 *
 * <p>The sleigh flies forward all the time at one speed. A and D turn it, space climbs and shift dives. A boost, like a firework on an elytra, makes it much faster and then dies down; during it the turn rate is
 * cut, so the faster sleigh is harder to steer, but steering is never blocked. Nothing steers the sleigh but the player.
 * It cannot pass through blocks, like anything in the game: along the direction it is blocked in it does not move, in
 * the others it does, so it slides along a wall. The edge of the flight area is such a wall too.
 */
final class RaceFlight {

    /**
     * Whether a sleigh whose feet are at the point is inside a block.
     */
    interface Collision {

        boolean blocked(double x, double y, double z);
    }

    /**
     * The pitch comes back to the level at this part of the turn rate.
     */
    private static final double PITCH_RATE = 1.6;
    /**
     * A move is made in steps of at most this many blocks, so a fast sleigh cannot jump through a thin wall.
     */
    private static final double STEP_BLOCKS = 0.4;

    private final RacePayload.Flight settings;
    private final Collision collision;

    private double x, y, z;
    /**
     * Heading and pitch in degrees, the way Minecraft counts them: the direction of the flight is
     * {@code (-sin(yaw) * cos(pitch), -sin(pitch), cos(yaw) * cos(pitch))}.
     */
    private float yaw;
    private float pitch;
    private double boostLeft;
    private double cooldownLeft;

    RaceFlight(RacePayload.Flight settings, double[] spawn, float yaw, Collision collision) {
        this.settings = settings;
        this.collision = collision;
        this.x = spawn[0];
        this.y = spawn[1];
        this.z = spawn[2];
        this.yaw = yaw;
    }

    /**
     * Moves the sleigh.
     *
     * @param seconds  time since the last step
     * @param turn  1 to turn left (A), -1 to turn right (D)
     * @param climb 1 to climb (space), -1 to dive (shift)
     */
    void step(double seconds, int turn, int climb) {
        boostLeft = Math.max(0, boostLeft - seconds);
        cooldownLeft = Math.max(0, cooldownLeft - seconds);
        double boostFactor = boostLeft > 0 ? settings.getBoostTurnFactor() : 1;
        double rate = settings.getTurnRate() * boostFactor * seconds;

        // Turning left is a smaller yaw: facing south (yaw 0) the left hand is east (yaw -90).
        yaw -= turn * rate;
        double aimPitch = climb > 0 ? -settings.getMaxPitch() : climb < 0 ? settings.getMaxPitch() : 0;
        pitch += clamp(aimPitch - pitch, settings.getTurnRate() * PITCH_RATE * boostFactor * seconds);
        pitch = (float) limitPitch(pitch);

        double distance = getSpeed() * seconds;
        double yawRadians = Math.toRadians(yaw);
        double pitchRadians = Math.toRadians(pitch);
        double dx = -Math.sin(yawRadians) * Math.cos(pitchRadians);
        double dy = -Math.sin(pitchRadians);
        double dz = Math.cos(yawRadians) * Math.cos(pitchRadians);

        int steps = Math.max(1, (int) Math.ceil(distance / STEP_BLOCKS));
        for (int i = 0; i < steps; i++) {
            // One direction after the other, the way the game moves things: what is blocked in one direction does not
            // stop the move in the others. A sleigh that is inside a block already (it started there) may leave it.
            boolean inside = collision.blocked(x, y, z);
            double nextY = clamp(y + dy * distance / steps, settings.getMinY(), settings.getMaxY());
            if (inside || !collision.blocked(x, nextY, z)) {
                y = nextY;
            }
            double nextX = clamp(x + dx * distance / steps, settings.getMinX(), settings.getMaxX());
            if (inside || !collision.blocked(nextX, y, z)) {
                x = nextX;
            }
            double nextZ = clamp(z + dz * distance / steps, settings.getMinZ(), settings.getMaxZ());
            if (inside || !collision.blocked(x, y, nextZ)) {
                z = nextZ;
            }
        }
    }

    /**
     * A boost, when the cooldown of the last one is over.
     */
    boolean boost() {
        if (cooldownLeft > 0) {
            return false;
        }
        boostLeft = settings.getBoostSeconds();
        cooldownLeft = settings.getBoostCooldown();
        return true;
    }

    private double limitPitch(double value) {
        return Math.max(-settings.getMaxPitch(), Math.min(settings.getMaxPitch(), value));
    }

    private static double clamp(double value, double limit) {
        return Math.max(-limit, Math.min(limit, value));
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    double getX() {
        return x;
    }

    double getY() {
        return y;
    }

    double getZ() {
        return z;
    }

    float getYaw() {
        return yaw;
    }

    float getPitch() {
        return pitch;
    }

    /**
     * Blocks per second. The boost starts at full speed and runs out smoothly, like a firework.
     */
    double getSpeed() {
        double boostShare = settings.getBoostSeconds() <= 0 ? 0 : boostLeft / settings.getBoostSeconds();
        return settings.getCruiseSpeed() + (settings.getBoostSpeed() - settings.getCruiseSpeed()) * boostShare;
    }

    /**
     * Seconds until the boost can be used again, 0 when it can.
     */
    double getCooldownLeft() {
        return cooldownLeft;
    }

    boolean isBoosting() {
        return boostLeft > 0;
    }

}
