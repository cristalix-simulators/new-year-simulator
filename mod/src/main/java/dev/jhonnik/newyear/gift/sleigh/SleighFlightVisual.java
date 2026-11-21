package dev.jhonnik.newyear.gift.sleigh;

import dev.matswuuu.simulator.Bean;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.entity.FakeEntityPlayer;
import dev.xdark.clientapi.event.render.EntitiesRenderPost;
import dev.xdark.clientapi.event.render.EntitiesRenderPre;
import dev.xdark.clientapi.event.render.OrientCamera;
import dev.xdark.clientapi.renderer.entity.RenderManager;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;

final class SleighFlightVisual implements Bean {

    // Seat position in model units, with the player origin lowered to align the hips.
    private static final double RIDER_X = -8.0 / 16;
    private static final double RIDER_Y = -2.0 / 16;
    private static final double RIDER_Z = 9.0 / 16;

    private final List<SleighGiftDrop> drops = new ArrayList<>();
    private SleighPayload.View view;
    private long receivedAt;
    private boolean active;
    private FakeEntityPlayer rider;
    private World world;
    private WorldBedrockModel model;
    private boolean wasInvisible;
    private double x, y, z;
    private float heading;
    private float cameraHeading;
    private float previousViewYaw, previousViewPitch;
    private boolean renderViewOverridden;
    private long lastFrame;
    private boolean positioned;

    @Override
    public void init() {
        Enginex.registerEvent(OrientCamera.class, this::camera);
        Enginex.registerEvent(EntitiesRenderPre.class, event -> {
            if (!active || view == null) {
                return;
            }
            updateRiderRotation();
            RenderManager renderer = Enginex.getMinecraft().getEntityRenderManager();
            previousViewYaw = renderer.getPlayerViewY();
            previousViewPitch = renderer.getPlayerViewX();
            renderViewOverridden = true;
            renderer.setPlayerViewY(cameraHeading);
            renderer.setPlayerViewX(cameraPitch());
        });
        Enginex.registerEvent(EntitiesRenderPost.class, event -> restoreRenderView());
    }

    void update(SleighPayload.View view, long receivedAt) {
        if (!view.isFlying()) {
            clear();
            return;
        }
        boolean wasActive = active;
        this.view = view;
        this.receivedAt = receivedAt;
        active = true;
        if (!wasActive) {
            createVisuals();
        }
    }

    boolean isWorldChanged() {
        return active && Enginex.getMinecraft().getWorld() != world;
    }

    void tick() {
        drops.removeIf(drop -> {
            if (!drop.isFinished()) {
                return false;
            }
            drop.dispose();
            return true;
        });
    }

    void dropGift() {
        if (!active || view.getGiftModel() == null || view.getDropTarget() == null) {
            return;
        }
        double progress = elapsed() / (double) Math.max(1, view.getDurationMillis());
        boolean hit = Math.abs(progress - view.getTargetCenter()) <= view.getTargetWidth() / 2;
        SleighGiftDrop drop = new SleighGiftDrop(view.getGiftModel(), x, y + 0.5, z, view.getDropTarget(), hit);
        drops.add(drop);
        WorldContext.get().addChild(drop);
    }

    private long elapsed() {
        return view.getElapsedMillis() + System.currentTimeMillis() - receivedAt;
    }

    private void frame() {
        if (!active || view == null || view.getFrom() == null || view.getTo() == null) {
            return;
        }
        double t = view.isWindow() ? 1 : Math.max(0, Math.min(1, elapsed() / (double) Math.max(1, view.getDurationMillis())));
        double[] from = view.getFrom(), to = view.getTo();
        long now = System.nanoTime();
        double blend = positioned ? 1 - Math.exp(-Math.max(0, now - lastFrame) / 80_000_000.0) : 1;
        x += (from[0] + (to[0] - from[0]) * t - x) * blend;
        y += (from[1] + (to[1] - from[1]) * t - y) * blend;
        z += (from[2] + (to[2] - from[2]) * t - z) * blend;
        double turnBlend = positioned ? 1 - Math.exp(-Math.max(0, now - lastFrame) / 180_000_000.0) : 1;
        lastFrame = now;
        positioned = true;
        if (Math.hypot(to[0] - from[0], to[2] - from[2]) > 0.001) {
            heading = (float) Math.toDegrees(Math.atan2(-(to[0] - from[0]), to[2] - from[2]));
        }
        double delta = Math.toRadians(heading - cameraHeading);
        double turn = Math.toDegrees(Math.atan2(Math.sin(delta), Math.cos(delta)));
        cameraHeading += turn * turnBlend;
        double modelYaw = heading + view.getModelYaw();
        if (rider != null) {
            double rotation = Math.toRadians(modelYaw);
            double scale = view.getModel() == null ? 1 : view.getModel().getScale();
            double offsetX = (RIDER_X * Math.cos(rotation) + RIDER_Z * Math.sin(rotation)) * scale;
            double offsetZ = (RIDER_Z * Math.cos(rotation) - RIDER_X * Math.sin(rotation)) * scale;
            rider.teleport(x + offsetX, y + RIDER_Y * scale, z + offsetZ);
            updateRiderRotation();
        }
        if (model != null) {
            model.setPos(new V3(x, y, z));
            model.setRotation(new V3(0, modelYaw, 0));
        }
        Enginex.getMinecraft().getPlayer().setInvisible(true);
    }

    private void updateRiderRotation() {
        if (rider == null) {
            return;
        }
        rider.setAngle(heading, 0);
        rider.setPrevRotationPitch(0);
        rider.setRenderYawOffset(heading);
        rider.setPrevRenderYawOffset(heading);
        rider.setRotationYawHead(heading);
        rider.setPrevRotationYawHead(heading);
    }

    private float cameraPitch() {
        return (float) Math.toDegrees(Math.atan2(view.getCameraHeight(), view.getCameraSide()));
    }

    private void restoreRenderView() {
        if (!renderViewOverridden) {
            return;
        }
        renderViewOverridden = false;
        RenderManager renderer = Enginex.getMinecraft().getEntityRenderManager();
        renderer.setPlayerViewY(previousViewYaw);
        renderer.setPlayerViewX(previousViewPitch);
    }

    private void createVisuals() {
        positioned = false;
        heading = Enginex.getMinecraft().getPlayer().getRotationYaw();
        cameraHeading = heading;
        world = Enginex.getMinecraft().getWorld();
        wasInvisible = Enginex.getMinecraft().getPlayer().isInvisible();
        rider = Enginex.getClientApi().entityProvider().newFakePlayer(Enginex.getMinecraft().getPlayer());
        rider.setNoGravity(true);
        rider.setInvisible(false);
        rider.enableRidingAnimation();
        if (view.getModel() != null) {
            model = new WorldBedrockModel(view.getModel().getPath());
            model.setInteractive(false);
            model.setEnableFrustumCulling(false);
            model.setWorldRenderDistance(512);
            model.setScale(view.getModel().getScale());
            if (view.getModel().getAnimation() != null) {
                model.setAnimation(view.getModel().getAnimation());
            }
            WorldContext.get().addChild(model);
        }
        frame();
        rider.spawn();
    }

    private void camera(OrientCamera event) {
        if (!active || view == null || Enginex.getMinecraft().getPlayer() == null) {
            return;
        }
        frame();
        double distance = view.getCameraSide();
        double height = view.getCameraHeight();
        double angle = Math.toRadians(cameraHeading);
        double cameraX = x + Math.sin(angle) * distance;
        double cameraY = y + 1.2 + height;
        double cameraZ = z - Math.cos(angle) * distance;
        float pitch = cameraPitch();
        Entity origin = Enginex.getMinecraft().getRenderViewEntity();
        // Use exactly the same origin as EngineX WorldContext, including the last-tick coordinates.
        double partial = Enginex.getRenderPartialTicks();
        double originX = origin.getLastX() + (origin.getX() - origin.getLastX()) * partial;
        double originY = origin.getLastY() + (origin.getY() - origin.getLastY()) * partial;
        double originZ = origin.getLastZ() + (origin.getZ() - origin.getLastZ()) * partial;
        event.setCancelled(true);
        GL11.glLoadIdentity();
        GL11.glRotatef(pitch, 1, 0, 0);
        GL11.glRotatef(cameraHeading + 180, 0, 1, 0);
        GL11.glTranslated(originX - cameraX, originY - cameraY, originZ - cameraZ);
        Enginex.getMinecraft().getEntityRenderer().getCamera().setPosition(cameraX, cameraY, cameraZ);
    }

    void clear() {
        restoreRenderView();
        for (SleighGiftDrop drop : drops) {
            drop.dispose();
        }
        drops.clear();
        if (rider != null) {
            rider.remove();
            rider = null;
        }
        if (model != null) {
            WorldContext.get().removeChild(model);
            if (model.getModel() != null) {
                model.getModel().resetContext(model.getRenderId());
            }
            model = null;
        }
        if (Enginex.getMinecraft().getPlayer() != null && world == Enginex.getMinecraft().getWorld())
        {
            Enginex.getMinecraft().getPlayer().setInvisible(wasInvisible);
        }
        world = null;
        active = false;
        view = null;
    }

    @Override
    public void destroy() {
        clear();
    }
}
