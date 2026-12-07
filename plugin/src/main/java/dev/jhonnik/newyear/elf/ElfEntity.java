package dev.jhonnik.newyear.elf;

import dev.matswuuu.fakeentity.FakeEntityAPI;
import dev.matswuuu.fakeentity.entity.FakeEntityType;
import dev.matswuuu.fakeentity.entity.SimpleFakeLivingEntity;
import dev.matswuuu.fakeentity.packet.MovementQuantizer;
import dev.matswuuu.fakeentity.pathfinding.Path;
import dev.matswuuu.fakeentity.pathfinding.PathPoint;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import net.minecraft.server.v1_12_R1.Packet;
import net.minecraft.server.v1_12_R1.PacketPlayOutEntity;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import ru.cristalix.core.model.BedrockModelParameters;

import java.util.*;

public class ElfEntity extends SimpleFakeLivingEntity {

    private static final int PATH_RETRY_TICKS = 40;
    private static final int STALLED_TICKS = 120;
    private static final double MIN_PROGRESS_SQUARED = 0.0025D;

    private final UUID ownerId;
    private final ModelDisplay modelDisplay;

    private Location desiredTarget;
    private boolean waitingForPath;
    private int tickNumber;
    private int lastRequestTick;
    private Location lastProgressLocation;
    private int lastProgressTick;

    private double movementSpeed;
    private String animation;

    public ElfEntity(
            FakeEntityAPI api,
            UUID ownerId,
            Location spawnLocation,
            ModelDisplay modelDisplay
    ) {
        super(
                api,
                FakeEntityType.of(EntityType.ARMOR_STAND),
                spawnLocation
        );

        this.ownerId = Objects.requireNonNull(ownerId);
        this.modelDisplay = Objects.requireNonNull(modelDisplay);

        setHeadYaw(spawnLocation.getYaw());

        setVisibility(player -> ownerId.equals(player.getUniqueId()));

        setSilent(true);
        setMaxHealth(999);
        setHealth(999);

        getNavigator().setReachDistance(0.1D);
        lastProgressLocation = spawnLocation.clone();
    }

    @Override
    public void spawn() {
        super.spawn();

        updateCustomNBT(nbt -> {
            nbt.setString("bedrockModel2", modelDisplay.getPath());

            if (modelDisplay.getTexturePath() != null && !modelDisplay.getTexturePath().isBlank()) {
                nbt.setString(BedrockModelParameters.TEXTURE, modelDisplay.getTexturePath());
            }

            animation = animationOrIdle(modelDisplay.getAnimation());
            nbt.setString(BedrockModelParameters.ANIMATION, animation);

            return nbt;
        });
    }

    @Override
    protected void appendUpdatePackets(List<Packet<?>> packets) {
        super.appendUpdatePackets(packets);

        boolean movedWithoutRotation = packets.stream().anyMatch(
                packet -> packet instanceof PacketPlayOutEntity.PacketPlayOutRelEntityMove
        );

        if (!movedWithoutRotation) {
            return;
        }

        Location location = getLocation();

        packets.add(new PacketPlayOutEntity.PacketPlayOutEntityLook(
                getEntityId(),
                MovementQuantizer.angle(location.getYaw()),
                MovementQuantizer.angle(location.getPitch()),
                isOnGround()
        ));
    }

    @Override
    protected void tickMovement() {
        if (getNavigator().isActive() && !currentPathMatchesDesiredTarget()) {
            stopMoving();
        }

        if (getNavigator().isActive()) {
            Location current = getLocation();
            Location requested = getNavigator().move(current, api.getTickDuration());

            Location safe = resolveGroundStep(current, requested);

            if (safe == null) {
                stopMoving();
            } else {
                setLocation(safe);
                setHeadYaw(safe.getYaw());
            }
        }

        finishApproach();
    }

    private Location resolveGroundStep(Location current, Location requested) {
        if (current.getWorld() == null || !current.getWorld().equals(requested.getWorld())) {
            return null;
        }

        int baseY = current.getBlockY();

        int[] heights = {baseY, baseY + 1, baseY - 1};

        for (int feetY : heights) {
            Location candidate = requested.clone();
            candidate.setY(feetY);

            if (!hasStandingRoom(candidate)) {
                continue;
            }

            if (feetY > current.getY() + 0.001D) {
                Location raisedCurrent = current.clone();
                raisedCurrent.setY(feetY);

                if (!hasBodyRoom(raisedCurrent)) {
                    continue;
                }
            }

            return candidate;
        }

        return null;
    }

    private boolean hasStandingRoom(Location location) {
        if (!hasBodyRoom(location)) {
            return false;
        }

        double radius = 0.3D;

        int minX = (int) Math.floor(location.getX() - radius);
        int maxX = (int) Math.floor(location.getX() + radius);
        int minZ = (int) Math.floor(location.getZ() - radius);
        int maxZ = (int) Math.floor(location.getZ() + radius);

        int groundY = location.getBlockY() - 1;

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                if (location.getWorld().getBlockAt(x, groundY, z).getType().isSolid()) {
                    return true;
                }
            }
        }

        return false;
    }

    private boolean hasBodyRoom(Location location) {
        double radius = 0.3D;

        int minX = (int) Math.floor(location.getX() - radius);
        int maxX = (int) Math.floor(location.getX() + radius);
        int minZ = (int) Math.floor(location.getZ() - radius);
        int maxZ = (int) Math.floor(location.getZ() + radius);
        int minY = location.getBlockY();
        int maxY = (int) Math.floor(location.getY() + 1.8D);

        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    if (!location.getWorld().isChunkLoaded(x >> 4, z >> 4)) {
                        return false;
                    }

                    var block = location.getWorld().getBlockAt(x, y, z);

                    if (block.getType().isSolid() || block.isLiquid()) {
                        return false;
                    }
                }
            }
        }

        return true;
    }

    @Override
    public void onTick() {
        tickNumber++;

        Location current = getLocation();

        if (lastProgressLocation == null
                || !current.getWorld().equals(lastProgressLocation.getWorld())
                || current.distanceSquared(lastProgressLocation) >= MIN_PROGRESS_SQUARED) {
            lastProgressLocation = current;
            lastProgressTick = tickNumber;
        }

        if (getNavigator().isActive()) {
            waitingForPath = false;
        }
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public void navigateTo(Location target, double speed) {
        if (target == null || target.getWorld() == null || !target.getWorld().equals(getWorld())) {
            return;
        }

        boolean sameTarget =
                desiredTarget != null
                        && desiredTarget.getWorld().equals(target.getWorld())
                        && desiredTarget.distanceSquared(target) < 0.01D;

        if (sameTarget && getNavigator().isActive()) {
            return;
        }

        if (sameTarget && canFinishApproach()) {
            return;
        }

        if (sameTarget && waitingForPath && tickNumber - lastRequestTick < PATH_RETRY_TICKS) {
            return;
        }

        desiredTarget = target.clone();
        movementSpeed = speed;
        waitingForPath = true;
        lastRequestTick = tickNumber;

        if (!sameTarget) {
            lastProgressLocation = getLocation();
            lastProgressTick = tickNumber;
        }

        stopMoving();

        Path path = findGroundPath(getLocation(), target);

        if (path != null) {
            setPath(path, speed);
            waitingForPath = false;
        }
    }

    public boolean isNavigationStalled() {
        return desiredTarget != null && !isNear(desiredTarget, 0.25D)
                && tickNumber - lastProgressTick >= STALLED_TICKS;
    }

    public void stopNavigation() {
        desiredTarget = null;
        waitingForPath = false;
        stopMoving();
    }

    private boolean canFinishApproach() {
        if (desiredTarget == null || getNavigator().isActive()) {
            return false;
        }

        Location current = getLocation();

        return current.getWorld().equals(desiredTarget.getWorld())
                && current.getBlockX() == desiredTarget.getBlockX()
                && current.getBlockY() == desiredTarget.getBlockY()
                && current.getBlockZ() == desiredTarget.getBlockZ()
                && current.distanceSquared(desiredTarget) <= 0.36D;
    }

    private void finishApproach() {
        if (!canFinishApproach()) {
            return;
        }

        Location current = getLocation();
        double dx = desiredTarget.getX() - current.getX();
        double dz = desiredTarget.getZ() - current.getZ();
        double distance = Math.hypot(dx, dz);

        if (distance <= 0.001D) {
            return;
        }

        double step = Math.min(movementSpeed / 20.0D, distance);
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));

        Location requested = current.clone().add(
                dx / distance * step,
                0.0D,
                dz / distance * step
        );
        requested.setYaw(yaw);
        requested.setPitch(0.0F);

        Location safe = resolveGroundStep(current, requested);

        if (safe == null) {
            return;
        }

        setLocation(safe);
        setHeadYaw(yaw);
    }

    public void face(Location target) {
        if (target == null || target.getWorld() == null || !target.getWorld().equals(getWorld())) {
            return;
        }

        Location current = getLocation();

        double dx = target.getX() - current.getX();
        double dz = target.getZ() - current.getZ();

        if (dx * dx + dz * dz <= 0.000001D) {
            return;
        }

        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));

        current.setYaw(yaw);
        current.setPitch(0.0F);

        setLocation(current);
        setHeadYaw(yaw);
    }

    public boolean isNear(Location target, double distance) {
        if (target == null || target.getWorld() == null || !target.getWorld().equals(getWorld())) {
            return false;
        }

        return getLocation().distanceSquared(target) <= distance * distance;
    }

    private static String animationOrIdle(String animation) {
        return animation == null || animation.isBlank() ? "idle" : animation;
    }

    public void setAnimation(String requested) {
        String selected = animationOrIdle(requested);
        if (selected.equals(animation)) {
            return;
        }
        animation = selected;

        updateCustomNBT(nbt -> {
            nbt.setString(BedrockModelParameters.ANIMATION, selected);
            return nbt;
        });
    }

    private boolean currentPathMatchesDesiredTarget() {
        if (desiredTarget == null) {
            return false;
        }

        var path = getNavigator().getPath();

        if (path == null) {
            return true;
        }

        List<PathPoint> points = path.getPoints();

        if (points.isEmpty()) {
            return false;
        }

        PathPoint last = points.getLast();

        return last.x() == desiredTarget.getBlockX()
                && last.y() == desiredTarget.getBlockY()
                && last.z() == desiredTarget.getBlockZ();
    }

    private record GroundNode(int x, int y, int z) {
    }

    private Path findGroundPath(Location from, Location target) {
        GroundNode start = new GroundNode(
                from.getBlockX(),
                from.getBlockY(),
                from.getBlockZ()
        );

        GroundNode goal = new GroundNode(
                target.getBlockX(),
                target.getBlockY(),
                target.getBlockZ()
        );

        if (!isGroundNodeWalkable(from, start) || !isGroundNodeWalkable(from, goal)) {
            return null;
        }

        ArrayDeque<GroundNode> queue = new ArrayDeque<>();
        Map<GroundNode, GroundNode> parents = new HashMap<>();

        queue.add(start);
        parents.put(start, null);

        int[][] directions = {
                {1, 0},
                {-1, 0},
                {0, 1},
                {0, -1}
        };

        int[] heightOffsets = {0, 1, -1};

        int checked = 0;

        while (!queue.isEmpty() && checked++ < 2048) {
            GroundNode current = queue.removeFirst();

            if (current.equals(goal)) {
                List<PathPoint> points = new ArrayList<>();

                for (GroundNode node = current; node != null; node = parents.get(node)) {
                    points.add(new PathPoint(node.x(), node.y(), node.z()));
                }

                Collections.reverse(points);
                return new Path(points);
            }

            for (int[] direction : directions) {
                int nextX = current.x() + direction[0];
                int nextZ = current.z() + direction[1];

                if (nextX < Math.min(start.x(), goal.x()) - 8
                        || nextX > Math.max(start.x(), goal.x()) + 8
                        || nextZ < Math.min(start.z(), goal.z()) - 8
                        || nextZ > Math.max(start.z(), goal.z()) + 8) {
                    continue;
                }

                for (int dy : heightOffsets) {
                    GroundNode next = new GroundNode(
                            nextX,
                            current.y() + dy,
                            nextZ
                    );

                    if (next.y() < 1 || next.y() > 253) {
                        continue;
                    }

                    if (!isGroundNodeWalkable(from, next)) {
                        continue;
                    }

                    GroundNode clearance = dy > 0
                            ? new GroundNode(current.x(), next.y(), current.z())
                            : new GroundNode(next.x(), current.y(), next.z()
                    );

                    if (!hasBodyRoom(nodeLocation(from, clearance))) {
                        continue;
                    }

                    if (!parents.containsKey(next)) {
                        parents.put(next, current);
                        queue.addLast(next);
                    }

                    break;
                }
            }
        }

        return null;
    }

    private Location nodeLocation(Location reference, GroundNode node) {
        return new Location(
                reference.getWorld(),
                node.x() + 0.5D,
                node.y(),
                node.z() + 0.5D
        );
    }

    private boolean isGroundNodeWalkable(Location reference, GroundNode node) {
        if (!reference.getWorld().isChunkLoaded(node.x() >> 4, node.z() >> 4)) {
            return false;
        }

        return hasStandingRoom(nodeLocation(reference, node));
    }
}