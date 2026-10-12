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
import gg.cristalix.enginex.element.carved.CarvedRectangle;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

public final class GiftThrowTrajectory extends Container implements Bean {

    private static final int POINT_COUNT = 72;
    private static final double MAX_TRACE_STEP = 0.25;

    private static final double POINT_SIZE = 1.8;
    private static final double MIN_VISIBLE_DISTANCE = 1.2;

    private static final Color DEFAULT_COLOR = new Color("#75DFFF");
    private static final Color HIT_COLOR = new Color("#65ED88");
    private static final Color PERFECT_COLOR = new Color("#FFD76B");
    private static final Color BLOCKED_COLOR = new Color("#FF7070");

    private final GiftThrowManager throwManager;

    private final CarvedRectangle[] points = new CarvedRectangle[POINT_COUNT];

    private int lastVisiblePoint = -1;

    public GiftThrowTrajectory(GiftThrowManager throwManager) {
        this.throwManager = throwManager;

        setInteractive(false);
        setWorldRenderDistance(-1);
        setEnableFrustumCulling(false);
        setOrigin(new V3());
        setSize(new V3());

        for (int index = 0; index < points.length; index++) {
            CarvedRectangle point = new CarvedRectangle();

            point.setSize(new V3(POINT_SIZE, POINT_SIZE));
            point.setCarveSize(POINT_SIZE * 0.2);
            point.setOutline(0);
            point.setAlpha(0.9);
            point.setOrigin(new V3(0.5, 0.5, 0.5));
            point.setColor(DEFAULT_COLOR);
            point.setInteractive(false);
            point.setEnabled(false);

            VisualUtils.registerRotation(point);

            points[index] = point;
            addChild(point);
        }

        registerEvent(
                PreTransformEvent.class,
                event -> updateTrajectory()
        );
    }

    @Override
    public void init() {
        WorldContext.add(this);
    }

    private void updateTrajectory() {
        hidePoints();

        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
        GiftThrowSettings settings = throwManager.getPreviewSettings();

        if (player == null || settings == null || Enginex.getScreen() != null) {
            return;
        }

        World world = player.getWorld();

        if (world == null) {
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

        Vec3d direction = player.getLookVec().normalize();

        double velocityX = direction.getX() * speed;
        double velocityY = direction.getY() * speed;
        double velocityZ = direction.getZ() * speed;

        double endTicks = settings.getMaxFlightTicks();
        Color color = DEFAULT_COLOR;

        for (GiftThrowTarget target : throwManager.getPreviewTargets()) {
            double crossing = GiftThrowMath.descendingCrossingTime(
                    originY,
                    velocityY,
                    settings.getGravity(),
                    target.getY()
            );

            if (!Double.isFinite(crossing) || crossing <= 0 || crossing > endTicks) {
                continue;
            }

            double x = GiftThrowMath.position(
                    originX,
                    velocityX,
                    crossing
            );

            double z = GiftThrowMath.position(
                    originZ,
                    velocityZ,
                    crossing
            );

            double distanceSquared =
                    GiftThrowMath.horizontalDistanceSquared(
                            x,
                            z,
                            target.getX(),
                            target.getZ()
                    );

            if (distanceSquared > target.getHitRadius() * target.getHitRadius()) {
                continue;
            }

            endTicks = crossing;

            boolean perfect = distanceSquared <= target.getPerfectRadius() * target.getPerfectRadius();

            color = perfect ? PERFECT_COLOR : HIT_COLOR;
        }

        Vec3d previous = Vec3d.of(originX, originY, originZ);
        double previousTicks = 0;

        for (int index = 0; index < points.length; index++) {
            double ticks = endTicks * (index + 1.0) / points.length;

            int steps = Math.max(1, (int) Math.ceil((ticks - previousTicks) / MAX_TRACE_STEP));

            for (int step = 1; step <= steps; step++) {
                double sampleTicks = previousTicks + (ticks - previousTicks) * step / steps;

                Vec3d next = pointAt(
                        originX, originY, originZ,
                        velocityX, velocityY, velocityZ,
                        settings.getGravity(),
                        sampleTicks
                );

                RayTraceResult hit = world.rayTraceBlocks(
                        previous, next,
                        false, true, false
                );

                if (hit != null && hit.getType() == RayTraceResult.Type.BLOCK) {
                    Vec3d hitPosition = hit.getHitVec();

                    if (hitPosition != null) {
                        showPoint(
                                index,
                                hitPosition.getX() - originX,
                                hitPosition.getY() - originY,
                                hitPosition.getZ() - originZ
                        );
                    }

                    recolor(BLOCKED_COLOR);
                    return;
                }

                previous = next;
            }

            showPoint(
                    index,
                    previous.getX() - originX,
                    previous.getY() - originY,
                    previous.getZ() - originZ
            );

            previousTicks = ticks;
        }

        recolor(color);
    }

    private Vec3d pointAt(
            double originX,
            double originY,
            double originZ,
            double velocityX,
            double velocityY,
            double velocityZ,
            double gravity,
            double ticks
    ) {
        return Vec3d.of(
                GiftThrowMath.position(originX, velocityX, ticks),
                GiftThrowMath.positionY(originY, velocityY, gravity, ticks),
                GiftThrowMath.position(originZ, velocityZ, ticks)
        );
    }

    private void showPoint(int index, double x, double y, double z) {
        double distanceSquared = x * x + y * y + z * z;

        if (distanceSquared < MIN_VISIBLE_DISTANCE * MIN_VISIBLE_DISTANCE) {
            return;
        }

        double distance = Math.sqrt(distanceSquared);

        double size = POINT_SIZE * Math.min(
                2.5,
                1.0 + distance * 0.035
        );

        CarvedRectangle point = points[index];

        point.setSize(new V3(size, size));
        point.setCarveSize(size * 0.2);

        point.setPos(new V3(
                -x * 16.0,
                -y * 16.0,
                z * 16.0
        ));

        point.setEnabled(true);
        lastVisiblePoint = index;
    }

    private void recolor(Color color) {
        double seconds = (System.nanoTime() % 10_000_000_000L) / 1_000_000_000.0;

        for (int index = 0; index < points.length; index++) {
            CarvedRectangle point = points[index];

            if (!point.isEnabled()) {
                continue;
            }

            point.setColor(color);

            double wave = 0.5 + 0.5 * Math.cos(index * 0.24 - seconds * Math.PI * 2.0);

            point.setAlpha(0.72 + wave * 0.28);
        }

        if (lastVisiblePoint >= 0) {
            CarvedRectangle endpoint = points[lastVisiblePoint];

            double pulse = 1.0 + 0.08 * Math.sin(seconds * Math.PI * 2.0);

            double size = endpoint.getSize().getX() * 2.0 * pulse;

            endpoint.setSize(new V3(size, size));
            endpoint.setCarveSize(size * 0.2);
            endpoint.setAlpha(1.0);
        }
    }

    private void hidePoints() {
        lastVisiblePoint = -1;

        for (CarvedRectangle point : points) {
            point.setEnabled(false);
        }
    }

    private double interpolate(double previous, double current, double partial) {
        return previous + (current - previous) * partial;
    }

    @Override
    public void destroy() {
        WorldContext.remove(this);
        hidePoints();
    }
}