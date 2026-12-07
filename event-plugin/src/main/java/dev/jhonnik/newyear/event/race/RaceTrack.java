package dev.jhonnik.newyear.event.race;

import dev.jhonnik.newyear.event.race.config.RaceConfig;
import lombok.extern.slf4j.Slf4j;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Makes the rings of a race: a closed loop in the flight area, near the start and as large as the distance of the
 * rings asks, so everybody flies the same way and stays together.
 *
 * <p>The loop has one of the {@link RaceShape}s, chosen at random from the ones the config allows. The rings sit at
 * equal distances along it and look along it, so the turn between two rings is always small enough to be flown.
 *
 * <p>The start is not on the loop, and the loop does not lead away from it, so the rings begin with a smooth curve from
 * the start that comes onto the loop along it: the first ring is straight ahead, and every ring after it is a gentle
 * turn from the one before. A ring that has a block in it is lifted a little, and
 * when that does not help the whole track is made again somewhere else.
 */
@Slf4j
final class RaceTrack {

    private static final int GENERATE_ATTEMPTS = 60;
    private static final int CIRCLE_SAMPLES = 12;
    /**
     * Where the ring is checked for blocks: across its plane the middle of the ring and its edge, and in front of it
     * and behind it, because the sleigh flies through it.
     */
    private static final double[] RING_PARTS = {0.5, 1};
    private static final double[] DEPTHS = {-1.5, 0, 1.5};
    private static final double LIFT_STEP = 2;
    private static final int LIFT_ATTEMPTS = 3;
    /**
     * The loop is made smaller this many times to fit the distance of the rings, and it is never smaller than this.
     */
    private static final int FIT_PASSES = 4;
    private static final double MIN_LOOP_RADIUS = 10;
    private static final int LENGTH_SAMPLES = 720;
    /**
     * Every new try of a track may put the loop this much further, in blocks, from the first place.
     */
    private static final double JITTER_STEP = 2;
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
     * Makes the track again, with another shape, phase and place of the loop, while a ring cannot be put clear of the
     * blocks. If no try is clean, the one with the fewest rings that are not is taken.
     *
     * @param bounds the flight area, {@code minX, maxX, minY, maxY, minZ, maxZ}: the loop is fitted into it
     */
    static Track generate(RaceConfig config, double[] bounds, Location spawn, Random random) {
        Track best = null;
        int bestBlocked = Integer.MAX_VALUE;
        for (int attempt = 0; attempt < GENERATE_ATTEMPTS && bestBlocked > 0; attempt++) {
            int[] blocked = {0};
            Track track = attempt(config, bounds, spawn, random, attempt, blocked);
            if (blocked[0] < bestBlocked) {
                best = track;
                bestBlocked = blocked[0];
            }
        }
        if (bestBlocked > 0) {
            log.warn("Race rings could not all be put clear of the blocks. blocked={}", bestBlocked);
        }
        return best;
    }

    private static Track attempt(RaceConfig config, double[] bounds, Location spawn, Random random, int attempt,
                                 int[] blocked) {
        int count = config.getRingCount();
        List<RaceShape> shapes = config.getShapes();
        RaceShape shape = shapes.isEmpty() ? RaceShape.ELLIPSE : shapes.get(random.nextInt(shapes.size()));
        double freeWave = Math.max(0, (bounds[3] - bounds[2]) / 2 - config.getRingRadius() - 2);
        double wave = Math.max(0, Math.min(config.getHeightWave(), freeWave));
        double direction = random.nextBoolean() ? 1 : -1;
        double start = random.nextDouble() * Math.PI * 2;
        double[] phases = {random.nextDouble() * Math.PI * 2, random.nextDouble() * Math.PI * 2,
                random.nextDouble() * Math.PI * 2};

        // The loop is as large as the arena allows, then made smaller until the rings are the wanted distance apart.
        double radiusX = Math.max(MIN_LOOP_RADIUS, (bounds[1] - bounds[0]) / 2 - config.getLoopMargin());
        double radiusZ = Math.max(MIN_LOOP_RADIUS, (bounds[5] - bounds[4]) / 2 - config.getLoopMargin());
        double wanted = count * config.getRingSpacing();
        for (int pass = 0; pass < FIT_PASSES; pass++) {
            double length = length(new Loop(shape, 0, 0, radiusX, radiusZ, 0, wave), phases);
            if (length <= wanted) {
                break;
            }
            radiusX = Math.max(MIN_LOOP_RADIUS, radiusX * wanted / length);
            radiusZ = Math.max(MIN_LOOP_RADIUS, radiusZ * wanted / length);
        }

        double[] middle = {(bounds[0] + bounds[1]) / 2, (bounds[4] + bounds[5]) / 2};
        double[] center = loopCenter(config, bounds, spawn, middle, radiusX, radiusZ, random, attempt);
        double height = clamp(spawn.getY() + config.getLoopHeight(),
                bounds[2] + config.getRingRadius() + 2 + wave, bounds[3] - config.getRingRadius() - 2 - wave,
                (bounds[2] + bounds[3]) / 2);
        Loop loop = new Loop(shape, center[0], center[1], radiusX, radiusZ, height, wave);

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
            if (!clear(world, position, normal, radius)) {
                blocked[0]++;
            }
            rings.add(new RaceRing(position, normal, radius));
        }
        return new Track(rings, loopStart);
    }

    /**
     * The middle of the loop: from the start toward the middle of the arena, far enough that the loop does not reach
     * back to the start, and inside the arena. Every new try moves it a little more at random, to get away from blocks.
     */
    private static double[] loopCenter(RaceConfig config, double[] bounds, Location spawn, double[] middle,
                                       double radiusX, double radiusZ, Random random, int attempt) {
        double dx = middle[0] - spawn.getX();
        double dz = middle[1] - spawn.getZ();
        double distance = Math.hypot(dx, dz);
        double wanted = Math.min(distance, config.getSpawnClearance() + Math.max(radiusX, radiusZ));
        double x = distance < 1e-6 ? middle[0] : spawn.getX() + dx / distance * wanted;
        double z = distance < 1e-6 ? middle[1] : spawn.getZ() + dz / distance * wanted;
        double jitter = JITTER_STEP * attempt;
        x += (random.nextDouble() * 2 - 1) * jitter;
        z += (random.nextDouble() * 2 - 1) * jitter;
        return new double[]{
                clamp(x, bounds[0] + config.getLoopMargin() + radiusX, bounds[1] - config.getLoopMargin() - radiusX,
                        middle[0]),
                clamp(z, bounds[4] + config.getLoopMargin() + radiusZ, bounds[5] - config.getLoopMargin() - radiusZ,
                        middle[1])};
    }

    /**
     * The value held between the limits; the fallback when there is no room between them.
     */
    private static double clamp(double value, double low, double high, double fallback) {
        return low > high ? fallback : Math.max(low, Math.min(high, value));
    }

    /**
     * The length of the loop along the way, measured as the sum of short steps.
     */
    private static double length(Loop loop, double[] phases) {
        double length = 0;
        double[] previous = point(loop, 0, phases);
        for (int i = 1; i <= LENGTH_SAMPLES; i++) {
            double[] next = point(loop, Math.PI * 2 * i / LENGTH_SAMPLES, phases);
            length += Math.sqrt(distanceSquared(previous, next));
            previous = next;
        }
        return length;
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
     * Lifts the ring a little, up to {@link #LIFT_ATTEMPTS} steps, until no block is in it. The ring may stand only in
     * free air: the middle, a ring of its edge, the half way and a hand either side of its plane are checked.
     *
     * @return whether the ring is clear in the end
     */
    private static boolean clear(World world, double[] position, double[] normal, double radius) {
        double[][] plane = plane(normal);
        for (int attempt = 0; attempt <= LIFT_ATTEMPTS; attempt++) {
            if (free(world, position, normal, plane[0], plane[1], radius)) {
                return true;
            }
            if (attempt == LIFT_ATTEMPTS || position[1] + LIFT_STEP > world.getMaxHeight() - 1) {
                return false;
            }
            position[1] += LIFT_STEP;
        }
        return false;
    }

    /**
     * Two unit vectors across a ring that looks along {@code normal}, the sides of the plane it stands in.
     */
    static double[][] plane(double[] normal) {
        double[] right = normalize(cross(normal, Math.abs(normal[1]) > 0.95 ? new double[]{1, 0, 0} : new double[]{0, 1, 0}));
        return new double[][]{right, cross(right, normal)};
    }

    private static boolean free(World world, double[] position, double[] normal, double[] right, double[] up,
                                 double radius) {
        for (double depth : DEPTHS) {
            double[] at = {position[0] + normal[0] * depth, position[1] + normal[1] * depth,
                    position[2] + normal[2] * depth};
            if (solid(world, at[0], at[1], at[2])) {
                return false;
            }
            for (double part : RING_PARTS) {
                for (int i = 0; i < CIRCLE_SAMPLES; i++) {
                    double angle = Math.PI * 2 * i / CIRCLE_SAMPLES;
                    double x = at[0] + (Math.cos(angle) * right[0] + Math.sin(angle) * up[0]) * radius * part;
                    double y = at[1] + (Math.cos(angle) * right[1] + Math.sin(angle) * up[1]) * radius * part;
                    double z = at[2] + (Math.cos(angle) * right[2] + Math.sin(angle) * up[2]) * radius * part;
                    if (solid(world, x, y, z)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private static boolean solid(World world, double x, double y, double z) {
        return world.getBlockAt((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)).getType() != Material.AIR;
    }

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
