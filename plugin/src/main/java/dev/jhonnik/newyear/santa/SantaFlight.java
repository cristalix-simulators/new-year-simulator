package dev.jhonnik.newyear.santa;

import lombok.Getter;
import org.bukkit.Location;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Getter
public final class SantaFlight {

    private final SantaBag bag;
    private final SantaFlightArea area;
    private final Map<UUID, Integer> remainingDrops;

    private final double speed;
    private final long takeoffEndsAt;

    private Location position;
    private Location segmentEnd;
    private Vector direction;

    private double[][] pathPoints;
    private double pathProgress;

    private long segmentStartedAt;
    private long segmentEndsAt;
    private int targetAttempts;
    private long nextTargetAt;
    private long nextDropAt;

    public SantaFlight(SantaBag bag, long now) {
        this.bag = bag;
        this.area = new SantaFlightArea(bag);
        this.remainingDrops = allocateGifts(bag.getContributionPoints(), bag.getConfig().getDrops().getGiftsPerFlight());

        var settings = bag.getConfig().getFlight();

        speed = SantaFlightArea.between(settings.getMinSpeed(), settings.getMaxSpeed());

        position = bag.getLocation();

        Location lifted = position.clone().add(
                0,
                settings.getTakeoffHeight(),
                0
        );

        pathPoints = createTakeoffPath(
                position,
                settings.getTakeoffHeight(),
                settings.getTakeoffRadius(),
                settings.getTakeoffTurns()
        );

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

            Vector tangent = segmentEnd.toVector().subtract(vector(pathPoints[pathPoints.length - 2]));

            direction = tangent.lengthSquared() > 0.000001D ? tangent.normalize() : null;

            segmentEnd = null;
            pathPoints = null;
        }

        if (now < nextTargetAt) {
            return;
        }

        var settings = bag.getConfig().getFlight();

        // Spread target selection across ticks instead of scanning all candidates at once.
        for (int i = 0; i < 2 && area.hasWorkBudget(); i++) {
            if (targetAttempts >= 2L * settings.getTargetSelectionAttempts()) {
                break;
            }
            double minDistance = targetAttempts++ < settings.getTargetSelectionAttempts()
                    ? settings.getMinTargetDistance() : 0.75D;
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

            targetAttempts = 0;
            nextTargetAt = 0;
            return;
        }

        if (targetAttempts >= 2L * settings.getTargetSelectionAttempts()) {
            targetAttempts = 0;
            nextTargetAt = now + 250;
        }
    }

    private double[][] createTakeoffPath(
            Location start,
            double height,
            double requestedRadius,
            double turns
    ) {
        double radius = requestedRadius;

        // Уменьшаем радиус, если рядом препятствия или граница зоны.
        for (int attempt = 0; attempt < 6; attempt++) {
            double[][] candidate = buildTakeoffPath(
                    start,
                    height,
                    radius,
                    turns
            );

            if (isTakeoffClear(candidate)) {
                return candidate;
            }

            radius *= 0.5;
        }

        // Если для спирали нет места, сохраняем прежний вертикальный взлёт.
        Vector first = start.toVector();
        Vector last = first.clone().add(new Vector(0, height, 0));

        return new double[][]{
                array(first),
                array(first),
                array(last),
                array(last)
        };
    }

    private double[][] buildTakeoffPath(Location start, double height, double radius, double turns) {
        int segments = Math.max(16, (int) Math.ceil(turns * 24));

        double[][] points = new double[segments * 3 + 1][];

        double step = 1.0 / segments;
        double heading = Math.toRadians(start.getYaw());

        for (int i = 0; i < segments; i++) {
            double from = i * step;
            double to = (i + 1) * step;

            Vector p0 = takeoffPoint(start, height, radius, turns, heading, from);

            Vector p3 = takeoffPoint(start, height, radius, turns, heading, to);

            Vector d0 = takeoffDerivative(start, height, radius, turns, heading, from);

            Vector d1 = takeoffDerivative(start, height, radius, turns, heading, to);

            int offset = i * 3;

            points[offset] = array(p0);

            points[offset + 1] = array(p0.clone().add(d0.multiply(step / 3)));

            points[offset + 2] = array(p3.clone().subtract(d1.multiply(step / 3)));

            points[offset + 3] = array(p3);
        }

        return points;
    }

    private static Vector takeoffPoint(
            Location start,
            double height,
            double radius,
            double turns,
            double heading,
            double progress
    ) {
        double u = Math.max(0, Math.min(1, progress));

        double t = u * u * (2 - u);

        double envelope = Math.sin(Math.PI * t);
        double currentRadius = radius * envelope * envelope;

        double angle = heading + Math.PI * 2 * turns * t;

        return start.toVector().add(new Vector(
                Math.cos(angle) * currentRadius,
                height * t,
                Math.sin(angle) * currentRadius
        ));
    }

    private static Vector takeoffDerivative(
            Location start,
            double height,
            double radius,
            double turns,
            double heading,
            double progress
    ) {
        double epsilon = 0.0001;

        double from = Math.max(0, progress - epsilon);
        double to = Math.min(1, progress + epsilon);

        Vector first = takeoffPoint(start, height, radius, turns, heading, from);

        Vector second = takeoffPoint(start, height, radius, turns, heading, to);

        return second.subtract(first).multiply(1 / (to - from));
    }

    private boolean isTakeoffClear(double[][] points) {
        Location first = bag.getFirstCorner();
        Location second = bag.getSecondCorner();

        double minX = Math.min(first.getX(), second.getX());
        double maxX = Math.max(first.getX(), second.getX());

        double minZ = Math.min(first.getZ(), second.getZ());
        double maxZ = Math.max(first.getZ(), second.getZ());

        int steps = Math.max(96, (points.length - 1) * 2);

        Location previous = position.clone();

        for (int i = 1; i <= steps; i++) {
            double[] coordinates = SantaPath.position(points, i / (double) steps);

            if (coordinates[0] < minX || coordinates[0] > maxX || coordinates[2] < minZ || coordinates[2] > maxZ) {
                return false;
            }

            Location next = new Location(
                    position.getWorld(),
                    coordinates[0],
                    coordinates[1],
                    coordinates[2]
            );

            boolean clear = next.getY() < position.getY() + 2
                    ? area.isFallClear(previous, next)
                    : area.isPathClear(previous, next);

            if (!clear) {
                return false;
            }

            previous = next;
        }

        return true;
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
        return now >= takeoffEndsAt && now >= nextDropAt && !remainingDrops.isEmpty();
    }

    public void scheduleNextDrop(long now) {
        var settings = bag.getConfig().getDrops();

        nextDropAt = now + (long) SantaFlightArea.between(
                settings.getMinInterval().toMillis(),
                settings.getMaxInterval().toMillis()
        );
    }

    private static Map<UUID, Integer> allocateGifts(Map<UUID, Integer> contributions, int giftCount) {
        Map<UUID, Integer> allocated = new HashMap<>();
        long totalPoints = contributions.values().stream().mapToLong(Integer::longValue).sum();
        if (totalPoints == 0) {
            return allocated;
        }

        List<UUID> byRemainder = new ArrayList<>(contributions.keySet());
        byRemainder.sort(Comparator.<UUID>comparingLong(
                        id -> (long) contributions.get(id) * giftCount % totalPoints)
                .reversed()
                .thenComparing(Comparator.<UUID>comparingInt(contributions::get).reversed())
                .thenComparing(Comparator.naturalOrder()));

        int unassigned = giftCount;
        for (UUID id : byRemainder) {
            int wholeShare = (int) ((long) contributions.get(id) * giftCount / totalPoints);
            if (wholeShare > 0) {
                allocated.put(id, wholeShare);
                unassigned -= wholeShare;
            }
        }
        for (int i = 0; i < unassigned; i++) {
            allocated.merge(byRemainder.get(i), 1, Integer::sum);
        }
        return allocated;
    }

    public Set<UUID> getParticipants() {
        return Set.copyOf(remainingDrops.keySet());
    }

    public int getDropBatchSize(UUID playerId, long now) {
        int remaining = remainingDrops.getOrDefault(playerId, 0);
        long interval = bag.getConfig().getDrops().getMaxInterval().toMillis();
        long opportunities = 1 + Math.max(0, bag.getPhaseEndsAt() - now - 1) / interval;
        return (int) Math.ceilDiv(remaining, opportunities);
    }

    public void recordDrops(UUID playerId, int count) {
        remainingDrops.computeIfPresent(playerId, (_, remaining) -> remaining > count ? remaining - count : null);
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
