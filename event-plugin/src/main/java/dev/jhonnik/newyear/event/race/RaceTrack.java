package dev.jhonnik.newyear.event.race;

import dev.jhonnik.newyear.event.race.config.RaceConfig;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Makes the rings of a race: a closed loop around the center of the flight area, so everybody flies the same way and
 * stays together.
 *
 * <p>The loop has one of the {@link RaceShape}s, chosen at random from the ones the config allows. The rings sit at
 * equal distances along it and look along it, so the turn between two rings is always small enough to be flown.
 *
 * <p>The start is not on the loop, and the loop does not lead away from it, so the rings begin with a smooth curve from
 * the start that comes onto the loop along it: the first ring is straight ahead, and every ring after it is a gentle
 * turn from the one before. A ring that has a block in it is lifted until it is free.
 */
final class RaceTrack {

    private static final int CIRCLE_SAMPLES = 8;
    private static final double LIFT_STEP = 2;
    private static final int LIFT_ATTEMPTS = 12;
    /**
     * The loop is measured at this many points, and the rings are put at equal distances along it, so they are evenly
     * spaced whatever the shape.
     */
    private static final int SAMPLES = 1440;
    /**
     * The middle of the first ring is this high above the feet of the rider at the start, the height of the body.
     */
    private static final double FIRST_RING_LIFT = 1;
    private static final int CURVE_SAMPLES = 200;
    /**
     * The loop is joined at the point where the curve from the start needs the smallest turn, but not closer than the
     * clearance and one ring step: some rings must fit in the curve.
     */
    private static final double MIN_CURVE_RINGS_FACTOR = 0.6;

    private RaceTrack() {
    }

    /**
     * @param loopStart where the loop begins in the list: the rings before it are the curve from the start, which is
     *                  flown once. After the last ring the race goes on from here.
     */
    record Track(List<RaceRing> rings, int loopStart) {
    }

    /**
     * @param bounds the flight area, {@code minX, maxX, minY, maxY, minZ, maxZ}: the loop is fitted into it
     */
    static Track generate(RaceConfig config, double[] bounds, Location spawn, Random random) {
        int count = config.getRingCount();
        List<RaceShape> shapes = config.getShapes();
        RaceShape shape = shapes.isEmpty() ? RaceShape.ELLIPSE : shapes.get(random.nextInt(shapes.size()));
        double halfHeight = (bounds[3] - bounds[2]) / 2;
        double freeWave = Math.max(0, halfHeight - config.getRingRadius() - 2);
        Loop loop = new Loop(shape,
                (bounds[0] + bounds[1]) / 2, (bounds[4] + bounds[5]) / 2,
                Math.max(10, (bounds[1] - bounds[0]) / 2 - config.getLoopMargin()),
                Math.max(10, (bounds[5] - bounds[4]) / 2 - config.getLoopMargin()),
                (bounds[2] + bounds[3]) / 2,
                shape.isFullWave() ? freeWave : Math.max(0, Math.min(config.getHeightWave(), freeWave)));
        double direction = random.nextBoolean() ? 1 : -1;
        double start = random.nextDouble() * Math.PI * 2;
        double[] phases = {random.nextDouble() * Math.PI * 2, random.nextDouble() * Math.PI * 2,
                random.nextDouble() * Math.PI * 2};

        List<double[]> positions = new ArrayList<>();
        List<double[]> tangents = new ArrayList<>();
        sample(loop, start, direction, phases, count, positions, tangents);

        double[] from = {spawn.getX(), spawn.getY(), spawn.getZ()};
        double spacing = averageStep(positions);
        int join = chooseJoin(positions, tangents, from, config.getSpawnClearance() + spacing);
        Collections.rotate(positions, -join);
        Collections.rotate(tangents, -join);

        List<double[]> points = new ArrayList<>();
        List<double[]> normals = new ArrayList<>();
        curve(from, positions.get(0), tangents.get(0), spacing, config.getSpawnClearance(), points, normals);
        int loopStart = points.size();
        for (int i = 0; i < count; i++) {
            points.add(positions.get(i));
            normals.add(normalize(new double[]{tangents.get(i)[0], 0, tangents.get(i)[2]}));
        }

        List<RaceRing> rings = new ArrayList<>();
        World world = spawn.getWorld();
        int total = points.size();
        for (int i = 0; i < total; i++) {
            double progress = total == 1 ? 0 : (double) i / (total - 1);
            double radius = config.getRingRadius() + (config.getMinRingRadius() - config.getRingRadius()) * progress;
            double[] position = points.get(i);
            // The rings stand upright and face along the way: the sleigh may climb or dive through them, and the model
            // only needs to be turned around the vertical axis.
            double[] normal = normals.get(i);
            clear(world, position, normal, radius);
            rings.add(new RaceRing(position, normal, radius));
        }
        return new Track(rings, loopStart);
    }

    /**
     * The mean distance between neighbouring rings of the loop.
     */
    private static double averageStep(List<double[]> positions) {
        double length = 0;
        for (int i = 0; i < positions.size(); i++) {
            length += Math.sqrt(distanceSquared(positions.get(i), positions.get((i + 1) % positions.size())));
        }
        return length / positions.size();
    }

    /**
     * The ring of the loop where the way from the start joins it: the one that the way reaches with the smallest turn
     * away from the direction of the loop, and far enough. If there is none far enough, the farthest.
     */
    private static int chooseJoin(List<double[]> positions, List<double[]> tangents, double[] from,
                                  double minDistance) {
        int best = -1;
        double bestTurn = Double.MAX_VALUE;
        int farthest = 0;
        double farthestDistance = -1;
        for (int i = 0; i < positions.size(); i++) {
            double dx = positions.get(i)[0] - from[0];
            double dz = positions.get(i)[2] - from[2];
            double distance = Math.hypot(dx, dz);
            if (distance > farthestDistance) {
                farthestDistance = distance;
                farthest = i;
            }
            if (distance < minDistance) {
                continue;
            }

            double[] tangent = normalize(new double[]{tangents.get(i)[0], 0, tangents.get(i)[2]});
            double turn = Math.abs(Math.atan2(dx / distance * tangent[2] - dz / distance * tangent[0],
                    dx / distance * tangent[0] + dz / distance * tangent[2]));
            if (turn < bestTurn) {
                bestTurn = turn;
                best = i;
            }
        }
        return best >= 0 ? best : farthest;
    }

    /**
     * The rings between the start and the loop: a smooth curve (a Hermite curve) that leaves the start already turned
     * half of the way toward the direction of the loop and comes onto the loop along it. The rings stand on it from
     * {@code firstAt} blocks from the start, one {@code spacing} apart, and look along it. It also climbs or sinks from
     * the height of the start to the height of the loop.
     */
    private static void curve(double[] from, double[] join, double[] joinTangent, double spacing, double firstAt,
                              List<double[]> points, List<double[]> normals) {
        double dx = join[0] - from[0];
        double dz = join[2] - from[2];
        double length = Math.hypot(dx, dz);
        double[] ahead = normalize(new double[]{dx, 0, dz});
        double[] tangent = normalize(new double[]{joinTangent[0], 0, joinTangent[2]});
        double turn = Math.atan2(ahead[0] * tangent[2] - ahead[2] * tangent[0],
                ahead[0] * tangent[0] + ahead[2] * tangent[2]);
        double start = Math.atan2(ahead[2], ahead[0]) + turn / 2;
        double[] leave = {Math.cos(start), Math.sin(start)};

        double[][] curve = new double[CURVE_SAMPLES + 1][];
        double[] distances = new double[CURVE_SAMPLES + 1];
        for (int i = 0; i <= CURVE_SAMPLES; i++) {
            double t = (double) i / CURVE_SAMPLES;
            double t2 = t * t;
            double t3 = t2 * t;
            double h00 = 2 * t3 - 3 * t2 + 1;
            double h10 = t3 - 2 * t2 + t;
            double h01 = -2 * t3 + 3 * t2;
            double h11 = t3 - t2;
            double x = h00 * from[0] + h10 * leave[0] * length + h01 * join[0] + h11 * tangent[0] * length;
            double z = h00 * from[2] + h10 * leave[1] * length + h01 * join[2] + h11 * tangent[2] * length;
            curve[i] = new double[]{x, z};
            distances[i] = i == 0 ? 0 : distances[i - 1] + Math.hypot(x - curve[i - 1][0], z - curve[i - 1][1]);
        }

        double total = distances[CURVE_SAMPLES];
        double startHeight = from[1] + FIRST_RING_LIFT;
        int index = 1;
        for (double at = firstAt; at <= total - spacing * MIN_CURVE_RINGS_FACTOR; at += spacing) {
            while (index < CURVE_SAMPLES && distances[index] < at) {
                index++;
            }
            double[] a = curve[index - 1];
            double[] b = curve[index];
            double share = (at - distances[index - 1]) / Math.max(1e-6, distances[index] - distances[index - 1]);
            double x = a[0] + (b[0] - a[0]) * share;
            double z = a[1] + (b[1] - a[1]) * share;
            double y = startHeight + (join[1] - startHeight) * (at / total);
            points.add(new double[]{x, y, z});
            normals.add(normalize(new double[]{b[0] - a[0], 0, b[1] - a[1]}));
        }
    }

    /**
     * The rings of the loop: {@code count} points at equal distances along it, and the way it goes at each of them.
     */
    private static void sample(Loop loop, double start, double direction, double[] phases, int count,
                               List<double[]> positions, List<double[]> tangents) {
        double[][] samples = new double[SAMPLES][];
        double[] lengths = new double[SAMPLES + 1];
        for (int i = 0; i < SAMPLES; i++) {
            samples[i] = point(loop, start + direction * Math.PI * 2 * i / SAMPLES, phases);
        }
        for (int i = 0; i < SAMPLES; i++) {
            lengths[i + 1] = lengths[i] + Math.sqrt(distanceSquared(samples[i], samples[(i + 1) % SAMPLES]));
        }

        int index = 0;
        for (int k = 0; k < count; k++) {
            double target = lengths[SAMPLES] * k / count;
            while (index < SAMPLES - 1 && lengths[index + 1] < target) {
                index++;
            }
            double span = lengths[index + 1] - lengths[index];
            double share = span < 1e-9 ? 0 : (target - lengths[index]) / span;
            double[] a = samples[index];
            double[] b = samples[(index + 1) % SAMPLES];
            positions.add(new double[]{a[0] + (b[0] - a[0]) * share, a[1] + (b[1] - a[1]) * share,
                    a[2] + (b[2] - a[2]) * share});
            tangents.add(normalize(subtract(samples[(index + 2) % SAMPLES], samples[(index - 1 + SAMPLES) % SAMPLES])));
        }
    }

    /**
     * The shape, the middle of the loop and its half sizes along both axes, the height it flies at and how far it goes
     * up and down.
     */
    private record Loop(RaceShape shape, double centerX, double centerZ, double radiusX, double radiusZ, double height,
                        double wave) {
    }

    private static double[] point(Loop loop, double angle, double[] phases) {
        double[] unit = loop.shape().at(angle, phases);
        return new double[]{loop.centerX() + unit[0] * loop.radiusX(), loop.height() + unit[2] * loop.wave(),
                loop.centerZ() + unit[1] * loop.radiusZ()};
    }

    /**
     * Lifts the ring until neither its middle nor its edge is inside a block.
     */
    private static void clear(World world, double[] position, double[] normal, double radius) {
        double[][] plane = plane(normal);
        double[] right = plane[0];
        double[] up = plane[1];
        for (int attempt = 0; attempt < LIFT_ATTEMPTS; attempt++) {
            if (free(world, position, right, up, radius) || position[1] + LIFT_STEP > world.getMaxHeight() - 1) {
                return;
            }
            position[1] += LIFT_STEP;
        }
    }

    /**
     * Two unit vectors across a ring that looks along {@code normal}, the sides of the plane it stands in.
     */
    static double[][] plane(double[] normal) {
        double[] right = normalize(cross(normal, Math.abs(normal[1]) > 0.95 ? new double[]{1, 0, 0} : new double[]{0, 1, 0}));
        return new double[][]{right, cross(right, normal)};
    }

    private static boolean free(World world, double[] position, double[] right, double[] up, double radius) {
        if (solid(world, position[0], position[1], position[2])) {
            return false;
        }
        for (int i = 0; i < CIRCLE_SAMPLES; i++) {
            double angle = Math.PI * 2 * i / CIRCLE_SAMPLES;
            double x = position[0] + (Math.cos(angle) * right[0] + Math.sin(angle) * up[0]) * radius;
            double y = position[1] + (Math.cos(angle) * right[1] + Math.sin(angle) * up[1]) * radius;
            double z = position[2] + (Math.cos(angle) * right[2] + Math.sin(angle) * up[2]) * radius;
            if (solid(world, x, y, z)) {
                return false;
            }
        }
        return true;
    }

    private static boolean solid(World world, double x, double y, double z) {
        return world.getBlockAt((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)).getType() != Material.AIR;
    }

    // ---------------------------------------------------------------- vectors

    private static double[] subtract(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] normalize(double[] v) {
        double length = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return length == 0 ? new double[]{0, 0, 1} : new double[]{v[0] / length, v[1] / length, v[2] / length};
    }

    private static double distanceSquared(double[] a, double[] b) {
        double dx = a[0] - b[0];
        double dy = a[1] - b[1];
        double dz = a[2] - b[2];
        return dx * dx + dy * dy + dz * dz;
    }

}
