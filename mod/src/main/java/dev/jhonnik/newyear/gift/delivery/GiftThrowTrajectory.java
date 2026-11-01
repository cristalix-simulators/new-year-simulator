package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.math.RayTraceResult;
import dev.xdark.clientapi.math.Vec3d;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.ArrayList;
import java.util.List;

public final class GiftThrowTrajectory extends Container implements Bean {

    private static final int POINT_COUNT = 24;
    private static final int MAX_SAMPLES = 2048;

    private static final long REFRESH_NANOS = 33_000_000L;

    private static final double MIN_DISTANCE = 1.1;
    private static final double TRACE_DISTANCE = 0.18;

    private static final Color ARC_COLOR = Palette.CYAN_LIGHT;
    private static final Color HIT_COLOR = Palette.GREEN_LIGHT;
    private static final Color PERFECT_COLOR = Palette.YELLOW_LIGHT;
    private static final Color BLOCKED_COLOR = Palette.RED_LIGHT;

    private final GiftThrowManager throwManager;

    private final Rectangle[] points = new Rectangle[POINT_COUNT];

    private final Container endpoint = new Container()
            .setSize(new V3(8, 8))
            .setOrigin(new V3(0.5, 0.5, 0.5))
            .setInteractive(false)
            .setEnabled(false);

    private final Rectangle[] endpointEdges = new Rectangle[4];

    private long lastUpdatedAt;
    private World previousWorld;

    public enum AimState {
        NONE,
        MISS,
        BLOCKED,
        HIT,
        PERFECT
    }

    private AimState aimState = AimState.NONE;

    private final Container targetMarker = new Container()
            .setSize(new V3(14, 12))
            .setOrigin(new V3(0.5, 0.5, 0.5))
            .setInteractive(false)
            .setEnabled(false);

    private final Rectangle[] targetMarkerParts = {
            edge(0, 0, 14, 2),
            edge(2, 2, 10, 2),
            edge(4, 4, 6, 2),
            edge(6, 6, 2, 6)
    };

    public GiftThrowTrajectory(GiftThrowManager throwManager) {
        this.throwManager = throwManager;

        setInteractive(false);
        setWorldRenderDistance(-1);
        setEnableFrustumCulling(false);
        setOrigin(new V3());
        setSize(new V3());

        for (int i = 0; i < points.length; i++) {
            Rectangle point = new Rectangle()
                    .setSize(new V3(2, 2))
                    .setOrigin(new V3(0.5, 0.5, 0.5))
                    .setColor(ARC_COLOR)
                    .setAlpha(0.65)
                    .setInteractive(false)
                    .setEnabled(false);

            VisualUtils.registerRotation(point);

            points[i] = point;
            addChild(point);
        }

        endpointEdges[0] = edge(0, 0, 8, 1);
        endpointEdges[1] = edge(0, 7, 8, 1);
        endpointEdges[2] = edge(0, 1, 1, 6);
        endpointEdges[3] = edge(7, 1, 1, 6);

        endpoint.addChild(endpointEdges);
        VisualUtils.registerRotation(endpoint);

        addChild(endpoint);
        targetMarker.addChild(targetMarkerParts);
        VisualUtils.registerRotation(targetMarker);
        addChild(targetMarker);

        registerEvent(
                PreTransformEvent.class,
                event -> updateTrajectory()
        );
    }

    private static Rectangle edge(double x, double y, double width, double height) {
        return new Rectangle()
                .setPos(new V3(x, y))
                .setSize(new V3(width, height))
                .setColor(ARC_COLOR)
                .setInteractive(false);
    }

    @Override
    public void init() {
        WorldContext.add(this);
    }

    public AimState getAimState() {
        return throwManager.isCharging() ? aimState : AimState.NONE;
    }

    private void updateTrajectory() {
        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();

        if (player == null || Enginex.getScreen() != null || !throwManager.isCharging()) {
            hide();
            return;
        }

        World world = player.getWorld();

        if (world == null) {
            hide();
            return;
        }

        if (world != previousWorld) {
            previousWorld = world;
            lastUpdatedAt = 0;
        }

        long now = System.nanoTime();

        if (now - lastUpdatedAt < REFRESH_NANOS) {
            return;
        }

        lastUpdatedAt = now;
        hideElements();

        GiftThrowSettings settings = throwManager.getPreviewSettings();

        if (settings == null
                || settings.getMaxFlightTicks() <= 0
                || !Double.isFinite(settings.getGravity())
                || settings.getGravity() <= 0) {
            return;
        }

        double partial = Enginex.getRenderPartialTicks();

        double originX = interpolate(player.getPrevX(), player.getX(), partial);

        double originY = interpolate(player.getPrevY(), player.getY(), partial) + player.getEyeHeight();

        double originZ = interpolate(player.getPrevZ(), player.getZ(), partial);

        setPos(new V3(originX, originY, originZ));

        double speed = GiftThrowMath.speed(
                throwManager.getChargeProgress(),
                settings.getMinSpeed(),
                settings.getMaxSpeed()
        );

        Vec3d look = player.getLookVec();

        double[] velocity = GiftThrowMath.launchVelocity(
                look.getX(),
                look.getY(),
                look.getZ(),
                speed
        );

        double gravity = settings.getGravity();
        double endTicks = settings.getMaxFlightTicks();

        boolean targetFound = false;
        Color endpointColor = ARC_COLOR;
        GiftThrowTarget selectedTarget = null;

        for (GiftThrowTarget target : throwManager.getPreviewTargets()) {
            if (target == null) {
                continue;
            }

            double crossing = GiftThrowMath.descendingCrossingTime(
                    originY,
                    velocity[1],
                    gravity,
                    target.getY()
            );

            if (!Double.isFinite(crossing) || crossing <= 0 || crossing > endTicks) {
                continue;
            }

            double x = GiftThrowMath.position(originX, velocity[0], crossing);

            double z = GiftThrowMath.position(originZ, velocity[2], crossing);

            double distanceSquared =
                    GiftThrowMath.horizontalDistanceSquared(x, z, target.getX(), target.getZ());

            if (distanceSquared > target.getHitRadius() * target.getHitRadius()) {
                continue;
            }

            targetFound = true;
            endTicks = crossing;
            selectedTarget = target;

            endpointColor = distanceSquared <= target.getPerfectRadius() * target.getPerfectRadius()
                    ? PERFECT_COLOR
                    : HIT_COLOR;
        }

        List<Vec3d> path = new ArrayList<>();
        List<Double> lengths = new ArrayList<>();

        Vec3d previous = Vec3d.of(originX, originY, originZ);

        path.add(previous);
        lengths.add(0.0);

        double ticks = 0;
        double totalLength = 0;

        for (int sample = 0; sample < MAX_SAMPLES && ticks < endTicks; sample++) {

            double verticalSpeed = velocity[1] - gravity * ticks;

            double currentSpeed = Math.sqrt(
                    velocity[0] * velocity[0] + velocity[2] * velocity[2] + verticalSpeed * verticalSpeed
            );

            double stepTicks = Math.min(0.25, TRACE_DISTANCE / Math.max(0.01, currentSpeed));

            double nextTicks = Math.min(endTicks, ticks + stepTicks);

            Vec3d next = pointAt(
                    originX,
                    originY,
                    originZ,
                    velocity,
                    gravity,
                    nextTicks
            );

            RayTraceResult collision = world.rayTraceBlocks(
                    previous,
                    next,
                    false,
                    true,
                    false
            );

            boolean blocked = collision != null
                    && collision.getType() == RayTraceResult.Type.BLOCK
                    && collision.getHitVec() != null;

            if (blocked) {
                Vec3d hit = collision.getHitVec();

                double segmentLength = distance(previous, next);

                double fraction = segmentLength > 0 ? Math.min(1, distance(previous, hit) / segmentLength) : 0;

                double hitTicks = ticks + (nextTicks - ticks) * fraction;

                if (!targetFound || hitTicks < endTicks - 0.0001) {
                    endpointColor = BLOCKED_COLOR;
                }

                next = hit;
            }

            totalLength += distance(previous, next);

            path.add(next);
            lengths.add(totalLength);

            previous = next;
            ticks = nextTicks;

            if (blocked) {
                break;
            }
        }

        if (ticks < endTicks && endpointColor != BLOCKED_COLOR) {
            endpointColor = ARC_COLOR;
        }

        if (endpointColor == BLOCKED_COLOR) {
            aimState = AimState.BLOCKED;
        } else if (endpointColor == PERFECT_COLOR) {
            aimState = AimState.PERFECT;
        } else if (endpointColor == HIT_COLOR) {
            aimState = AimState.HIT;
        } else {
            aimState = AimState.MISS;
        }

        Color trajectoryColor;

        switch (aimState) {
            case PERFECT:
                trajectoryColor = PERFECT_COLOR;
                break;

            case HIT:
                trajectoryColor = HIT_COLOR;
                break;

            case BLOCKED:
                trajectoryColor = BLOCKED_COLOR;
                break;

            default:
                trajectoryColor = ARC_COLOR;
                break;
        }

        boolean willHit = aimState == AimState.HIT || aimState == AimState.PERFECT;

        if (willHit && selectedTarget != null) {
            Vec3d markerPosition = Vec3d.of(
                    selectedTarget.getX(),
                    selectedTarget.getY() + 1.0,
                    selectedTarget.getZ()
            );

            targetMarker.setPos(
                    local(markerPosition, originX, originY, originZ)
            );

            double markerDistance = distance(path.get(0), markerPosition);

            targetMarker.setScale(Math.min(1.8, 1 + markerDistance * 0.025));

            for (Rectangle part : targetMarkerParts) {
                part.setColor(trajectoryColor);
            }

            targetMarker.setEnabled(true);
        }

        if (path.size() < 2 || totalLength < MIN_DISTANCE) {
            return;
        }

        int segment = 1;
        double visibleLength = totalLength - MIN_DISTANCE;

        for (int i = 0; i < points.length; i++) {
            double wantedLength = MIN_DISTANCE + visibleLength * (i + 1.0) / (points.length + 1.0);

            while (segment < lengths.size() - 1 && lengths.get(segment) < wantedLength) {
                segment++;
            }

            double fromLength = lengths.get(segment - 1);
            double toLength = lengths.get(segment);

            double fraction = toLength > fromLength ? (wantedLength - fromLength) / (toLength - fromLength) : 0;

            Vec3d position = interpolate(path.get(segment - 1), path.get(segment), fraction);

            double distance = distance(path.get(0), position);
            double size = 2 * Math.min(1.75, 1 + distance * 0.025);

            Rectangle point = points[i];
            point.setColor(trajectoryColor);

            point.setSize(new V3(size, size));
            point.setPos(local(position, originX, originY, originZ));
            point.setAlpha(0.45 + 0.25 * i / (points.length - 1.0));
            point.setEnabled(true);
        }

        Vec3d landing = path.get(path.size() - 1);

        endpoint.setPos(local(landing, originX, originY, originZ));

        endpoint.setScale(Math.min(1.65, 1 + distance(path.get(0), landing) * 0.02));

        for (Rectangle edge : endpointEdges) {
            edge.setColor(endpointColor);
        }

        endpoint.setEnabled(true);
    }

    private static Vec3d pointAt(
            double x,
            double y,
            double z,
            double[] velocity,
            double gravity,
            double ticks
    ) {
        return Vec3d.of(
                GiftThrowMath.position(x, velocity[0], ticks),
                GiftThrowMath.positionY(y, velocity[1], gravity, ticks),
                GiftThrowMath.position(z, velocity[2], ticks)
        );
    }

    private static V3 local(Vec3d point, double x, double y, double z) {
        return new V3(
                -(point.getX() - x) * 16,
                -(point.getY() - y) * 16,
                (point.getZ() - z) * 16
        );
    }

    private static Vec3d interpolate(Vec3d from, Vec3d to, double progress) {
        return Vec3d.of(
                interpolate(from.getX(), to.getX(), progress),
                interpolate(from.getY(), to.getY(), progress),
                interpolate(from.getZ(), to.getZ(), progress)
        );
    }

    private static double interpolate(double from, double to, double progress) {
        return from + (to - from) * progress;
    }

    private static double distance(Vec3d from, Vec3d to) {
        double x = to.getX() - from.getX();
        double y = to.getY() - from.getY();
        double z = to.getZ() - from.getZ();

        return Math.sqrt(x * x + y * y + z * z);
    }

    private void hideElements() {
        aimState = AimState.NONE;

        for (Rectangle point : points) {
            point.setEnabled(false);
        }

        endpoint.setEnabled(false);
        targetMarker.setEnabled(false);
    }

    private void hide() {
        hideElements();
        lastUpdatedAt = 0;
        previousWorld = null;
    }

    @Override
    public void destroy() {
        WorldContext.remove(this);
        hide();
    }
}
