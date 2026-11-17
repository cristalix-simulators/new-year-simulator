package dev.jhonnik.newyear.gift.sleigh.route;

import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.matswuuu.simulator.menu.exception.MenuException;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class SleighRoutePlanner {
    private static final double RADIUS = 0.8;
    private static final double HEIGHT = 2.2;
    private static final double STEP = 2;
    private static final int MAX_NODES = 8000;
    private static final int[][] DIRECTIONS = {
            {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1},
            {1, 0, 1}, {1, 0, -1}, {-1, 0, 1}, {-1, 0, -1},
            {0, 1, 0}, {0, -1, 0}
    };

    public List<Location> plan(Location from, Location to, double clearance) {
        if (!from.getWorld().equals(to.getWorld())) {
            throw new MenuException(NewYearI18n.SLEIGH_DIFFERENT_WORLD);
        }
        Space space = new Space(from.getWorld());
        Location destination = findArrival(space, to);
        if (isClear(space, from, destination)) {
            return List.of(destination);
        }

        double margin = Math.max(24, clearance * 12);
        double minX = Math.min(from.getX(), destination.getX()) - margin;
        double maxX = Math.max(from.getX(), destination.getX()) + margin;
        double minZ = Math.min(from.getZ(), destination.getZ()) - margin;
        double maxZ = Math.max(from.getZ(), destination.getZ()) + margin;
        double minY = Math.max(0, Math.min(from.getY(), destination.getY()) - STEP);
        double maxY = Math.min(from.getWorld().getMaxHeight() - HEIGHT - 1,
                Math.max(from.getY(), destination.getY()) + Math.max(4, clearance * 2));
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingDouble(Node::score));
        Map<Cell, Double> costs = new HashMap<>();
        Set<Cell> closed = new HashSet<>();
        Node start = new Node(new Cell(0, 0, 0), from.clone(), 0, from.distance(destination), null);
        open.add(start);
        costs.put(start.cell(), 0.0);
        while (!open.isEmpty() && closed.size() < MAX_NODES) {
            Node node = open.remove();
            if (!closed.add(node.cell())) {
                continue;
            }
            if (node.position().distanceSquared(destination) <= STEP * STEP * 4
                    && isClear(space, node.position(), destination)) {
                return simplify(space, from, restore(node, destination));
            }
            for (int[] direction : DIRECTIONS) {
                Cell cell = new Cell(node.cell().x() + direction[0], node.cell().y() + direction[1],
                        node.cell().z() + direction[2]);
                if (closed.contains(cell)) {
                    continue;
                }
                Location position = from.clone().add(cell.x() * STEP, cell.y() * STEP, cell.z() * STEP);
                if (position.getX() < minX || position.getX() > maxX || position.getZ() < minZ
                        || position.getZ() > maxZ || position.getY() < minY || position.getY() > maxY) {
                    continue;
                }
                double cost = node.cost() + node.position().distance(position) * (direction[1] == 0 ? 1 : 1.8);
                if (cost >= costs.getOrDefault(cell, Double.MAX_VALUE)
                        || !space.obstacles(position).isEmpty() || !isClear(space, node.position(), position)) {
                    continue;
                }
                costs.put(cell, cost);
                open.add(new Node(cell, position, cost, cost + position.distance(destination), node));
            }
        }
        throw new MenuException(NewYearI18n.SLEIGH_NO_DETOUR);
    }

    private Location findArrival(Space space, Location desired) {
        if (space.obstacles(desired).isEmpty()) {
            return desired.clone();
        }
        // A map point may sit against a wall; approach a nearby free position instead of rejecting the route.
        Location closest = null;
        double best = Double.MAX_VALUE;
        for (int dy = 0; dy <= 3; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    Location candidate = desired.clone().add(dx, dy, dz);
                    double distance = candidate.distanceSquared(desired);
                    if (distance < best && space.obstacles(candidate).isEmpty()) {
                        best = distance;
                        closest = candidate;
                    }
                }
            }
        }
        if (closest == null) {
            throw new MenuException(NewYearI18n.SLEIGH_DELIVERY_POINT_OBSTRUCTED);
        }
        return closest;
    }

    private List<Location> restore(Node node, Location destination) {
        List<Location> points = new ArrayList<>();
        points.add(destination.clone());
        while (node.parent() != null) {
            points.add(node.position());
            node = node.parent();
        }
        Collections.reverse(points);
        return points;
    }

    private List<Location> simplify(Space space, Location from, List<Location> points) {
        List<Location> result = new ArrayList<>();
        int index = 0;
        while (index < points.size()) {
            int next = points.size() - 1;
            while (next > index && !isClear(space, from, points.get(next))) {
                next--;
            }
            from = points.get(next);
            result.add(from.clone());
            index = next + 1;
        }
        return result;
    }

    public boolean isClear(Location from, Location to) {
        return isClear(new Space(from.getWorld()), from, to);
    }

    private boolean isClear(Space space, Location from, Location to) {
        // Allow leaving an initial overlap with decoration, but never enter a new obstacle.
        Set<BlockPosition> initial = space.obstacles(from);
        int steps = Math.max(1, (int) Math.ceil(from.distance(to) * 3));
        boolean escaped = initial.isEmpty();
        for (int i = 1; i <= steps; i++) {
            double progress = i / (double) steps;
            Location point = from.clone().add((to.getX() - from.getX()) * progress,
                    (to.getY() - from.getY()) * progress, (to.getZ() - from.getZ()) * progress);
            Set<BlockPosition> obstacles = space.obstacles(point);
            if (obstacles.isEmpty()) {
                escaped = true;
            } else if (escaped || !initial.containsAll(obstacles)) {
                return false;
            }
        }
        return true;
    }

    public double distance(Location from, List<Location> points) {
        double result = 0;
        for (Location point : points) {
            result += from.distance(point);
            from = point;
        }
        return result;
    }

    private record Cell(int x, int y, int z) {}
    private record BlockPosition(int x, int y, int z) {}
    private record Node(Cell cell, Location position, double cost, double score, Node parent) {}

    private static final class Space {
        private final World world;
        private final Map<BlockPosition, Boolean> blocked = new HashMap<>();

        private Space(World world) {
            this.world = world;
        }

        private Set<BlockPosition> obstacles(Location position) {
            Set<BlockPosition> result = new HashSet<>();
            for (int x = (int) Math.floor(position.getX() - RADIUS); x <= Math.floor(position.getX() + RADIUS); x++) {
                for (int z = (int) Math.floor(position.getZ() - RADIUS); z <= Math.floor(position.getZ() + RADIUS); z++) {
                    for (int y = (int) Math.floor(position.getY() + 0.15); y < Math.ceil(position.getY() + HEIGHT); y++) {
                        BlockPosition block = new BlockPosition(x, y, z);
                        if (blocked.computeIfAbsent(block, this::isBlocked)) {
                            result.add(block);
                        }
                    }
                }
            }
            return result;
        }

        private boolean isBlocked(BlockPosition position) {
            if (position.y() < 0 || position.y() >= world.getMaxHeight()) {
                return true;
            }
            Block block = world.getBlockAt(position.x(), position.y(), position.z());
            return block.getType().isSolid() || block.isLiquid();
        }
    }
}
