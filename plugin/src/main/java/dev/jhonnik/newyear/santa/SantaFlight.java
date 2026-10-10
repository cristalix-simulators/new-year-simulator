package dev.jhonnik.newyear.santa;

import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Getter
public final class SantaFlight {

    private final SantaBag bag;
    private final SantaFlightArea area;
    private final Set<UUID> participants;
    private final Map<UUID, Integer> dropCounts = new HashMap<>();

    private final double speed;
    private final long takeoffEndsAt;

    private Location position;
    private Location segmentEnd;
    private Vector direction;

    private double[][] pathPoints;
    private double pathProgress;

    private long segmentStartedAt;
    private long segmentEndsAt;
    private long nextTargetAt;
    private long nextDropAt;

    public SantaFlight(SantaBag bag, Set<UUID> participants, long now) {
        this.bag = bag;
        this.area = new SantaFlightArea(bag);
        this.participants = Set.copyOf(participants);

        var settings = bag.getConfig().getFlight();

        speed = SantaFlightArea.between(settings.getMinSpeed(), settings.getMaxSpeed());

        position = bag.getLocation();

        Location lifted = position.clone().add(
                0,
                settings.getTakeoffHeight(),
                0
        );

        Vector start = position.toVector();
        Vector end = lifted.toVector();

        pathPoints = new double[][]{array(start), array(start), array(end), array(end)};

        pathProgress = 0;
        segmentEnd = lifted;
        segmentStartedAt = now;
        segmentEndsAt = now + settings.getTakeoffDuration().toMillis();
        takeoffEndsAt = segmentEndsAt;

        scheduleNextDrop(takeoffEndsAt);
    }

    public Location getPosition() {
        return position.clone();
    }

    public void tick(long now) {
        if (segmentEnd != null) {
            pathProgress = Math.min(
                    1.0,
                    (double) (now - segmentStartedAt)
                            / (segmentEndsAt - segmentStartedAt)
            );

            double[] coordinates = SantaPath.position(
                    pathPoints,
                    pathProgress
            );

            float yaw = SantaPath.yaw(
                    pathPoints,
                    pathProgress,
                    position.getYaw()
            );

            position = new Location(
                    position.getWorld(),
                    coordinates[0],
                    coordinates[1],
                    coordinates[2],
                    yaw,
                    0
            );

            if (pathProgress < 1) {
                return;
            }

            Vector tangent = segmentEnd.toVector().subtract(vector(pathPoints[2]));

            direction = tangent.lengthSquared() > 0.000001D ? tangent.normalize() : null;

            segmentEnd = null;
            pathPoints = null;
        }

        if (now < nextTargetAt) {
            return;
        }

        var settings = bag.getConfig().getFlight();

        for (int pass = 0; pass < 2; pass++) {
            double minDistance = pass == 0 ? settings.getMinTargetDistance() : 0.75D;

            for (int i = 0; i < settings.getTargetSelectionAttempts(); i++) {
                Location target = area.randomTarget();

                if (target == null) {
                    continue;
                }

                Vector delta = target.toVector().subtract(position.toVector());
                double distance = delta.length();

                if (distance < minDistance) {
                    continue;
                }

                Vector nextDirection = delta.clone().normalize();

                Vector startDirection = direction == null
                        ? nextDirection.clone()
                        : direction.clone();

                double handleLength = distance / 3.0D;

                Vector firstControl = controlPoint(position.toVector(), startDirection, handleLength);

                Vector secondControl = controlPoint(target.toVector(), nextDirection.clone().multiply(-1), handleLength);

                if (firstControl == null || secondControl == null) {
                    continue;
                }
                double[][] candidate = {
                        array(position.toVector()),
                        array(firstControl),
                        array(secondControl),
                        array(target.toVector())
                };

                if (!isCurveClear(candidate, distance)) {
                    continue;
                }

                pathPoints = candidate;
                pathProgress = 0;
                segmentEnd = target;

                segmentStartedAt = now;
                segmentEndsAt = now + Math.max(1L, Math.round(curveLength(candidate) / speed * 1000));

                nextTargetAt = 0;
                return;
            }
        }

        nextTargetAt = now + 250;
    }

    private Vector controlPoint(Vector origin, Vector direction, double requestedLength) {
        Location first = bag.getFirstCorner();
        Location second = bag.getSecondCorner();

        double minX = Math.min(first.getX(), second.getX());
        double maxX = Math.max(first.getX(), second.getX());
        double minZ = Math.min(first.getZ(), second.getZ());
        double maxZ = Math.max(first.getZ(), second.getZ());

        double length = requestedLength;
        double dx = direction.getX();
        double dz = direction.getZ();

        if (dx > 0.000001) {
            length = Math.min(length, (maxX - origin.getX()) / dx);
        } else if (dx < -0.000001) {
            length = Math.min(length, (minX - origin.getX()) / dx);
        }

        if (dz > 0.000001) {
            length = Math.min(length, (maxZ - origin.getZ()) / dz);
        } else if (dz < -0.000001) {
            length = Math.min(length, (minZ - origin.getZ()) / dz);
        }

        if (length < 0.05) {
            return null;
        }

        return origin.clone().add(direction.clone().multiply(length));
    }

    private static double curveLength(double[][] points) {
        double length = 0;
        Vector previous = vector(points[0]);

        for (int i = 1; i <= 32; i++) {
            Vector current = vector(SantaPath.position(points, i / 32.0D));

            length += previous.distance(current);
            previous = current;
        }

        return length;
    }

    private boolean isCurveClear(double[][] points, double distance) {
        int steps = Math.max(16, (int) Math.ceil(distance * 2));

        Location firstCorner = bag.getFirstCorner();
        Location secondCorner = bag.getSecondCorner();

        double minX = Math.min(firstCorner.getX(), secondCorner.getX());
        double maxX = Math.max(firstCorner.getX(), secondCorner.getX());
        double minZ = Math.min(firstCorner.getZ(), secondCorner.getZ());
        double maxZ = Math.max(firstCorner.getZ(), secondCorner.getZ());

        Location previous = position.clone();

        for (int i = 0; i <= steps; i++) {
            double[] point = SantaPath.position(points, (double) i / steps);

            if (point[0] < minX || point[0] > maxX || point[2] < minZ || point[2] > maxZ) {
                return false;
            }

            Location next = new Location(
                    position.getWorld(),
                    point[0],
                    point[1],
                    point[2]
            );

            if (!area.isPathClear(previous, next)) {
                return false;
            }

            previous = next;
        }

        return true;
    }

    public boolean isDropDue(long now) {
        return now >= takeoffEndsAt && now >= nextDropAt;
    }

    public void scheduleNextDrop(long now) {
        var settings = bag.getConfig().getDrops();

        nextDropAt = now + (long) SantaFlightArea.between(
                settings.getMinInterval().toMillis(),
                settings.getMaxInterval().toMillis()
        );
    }

    public boolean canReceiveDrop(UUID playerId) {
        return dropCounts.getOrDefault(playerId, 0) < bag.getConfig().getDrops().getMaxPerPlayerPerCycle();
    }

    public void recordDrop(UUID playerId) {
        dropCounts.merge(playerId, 1, Integer::sum);
    }

    private static double[] array(Vector vector) {
        return new double[]{
                vector.getX(),
                vector.getY(),
                vector.getZ()
        };
    }

    private static Vector vector(double[] coordinates) {
        return new Vector(
                coordinates[0],
                coordinates[1],
                coordinates[2]
        );
    }
}