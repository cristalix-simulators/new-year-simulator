package dev.jhonnik.newyear.elf;

import dev.matswuuu.fakeentity.FakeEntityAPI;
import dev.matswuuu.fakeentity.entity.FakeEntityType;
import dev.matswuuu.fakeentity.entity.SimpleFakeLivingEntity;
import dev.matswuuu.fakeentity.packet.MovementQuantizer;
import dev.matswuuu.fakeentity.pathfinding.PathPoint;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import net.minecraft.server.v1_12_R1.Packet;
import net.minecraft.server.v1_12_R1.PacketPlayOutEntity;
import org.bukkit.Location;
import org.bukkit.entity.EntityType;
import ru.cristalix.core.model.BedrockModelParameters;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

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

            String animation = modelDisplay.getAnimation();

            nbt.setString(
                    BedrockModelParameters.ANIMATION,
                    animation == null || animation.isBlank() ? "idle" : animation
            );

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

        super.tickMovement();
        finishApproach();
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

        moveTo(target, speed);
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

        current.add(dx / distance * step, 0.0D, dz / distance * step);
        current.setYaw(yaw);
        current.setPitch(0.0F);

        setLocation(current);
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

    public void setAnimation(String animation) {
        String selected = animation == null || animation.isBlank() ? "idle" : animation;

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
}