package dev.jhonnik.newyear.gift.sleigh;

import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.NewYearSound;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.entity.FakeEntityPlayer;
import dev.xdark.clientapi.event.render.EntitiesRenderPost;
import dev.xdark.clientapi.event.render.EntitiesRenderPre;
import dev.xdark.clientapi.event.render.OrientCamera;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.ArrayList;
import java.util.List;

final class SleighFlightVisual implements Bean {

    private static final double TURN_SMOOTHING_NANOS = 300_000_000.0;

    private final List<SleighGiftDrop> drops = new ArrayList<>();
    private final SleighFlightCamera flightCamera = new SleighFlightCamera();
    private SleighPayload.View view;
    private long receivedAt;
    private boolean active;
    private FakeEntityPlayer rider;
    private EntityPlayerSP hiddenPlayer;
    private WorldBedrockModel model;
    private boolean wasInvisible;
    private double x, y, z;
    private float heading;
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
            flightCamera.beforeEntities();
        });
        Enginex.registerEvent(EntitiesRenderPost.class, event -> flightCamera.afterEntities());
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

    /**
     * Moves the player along with the sleigh each tick. The player is hidden, but the snow and the chunks around it
     * follow its position: left still until the server moves it, it jumps after the sleigh and the snow flickers.
     */
    void tick() {
        if (active && positioned && hiddenPlayer == Enginex.getMinecraft().getPlayer()) {
            hiddenPlayer.setMotion(0, 0, 0);
            hiddenPlayer.teleport(x, y, z);
        }
        drops.removeIf(drop -> {
            if (!drop.isFinished()) {
                return false;
            }
            SoundPlayer.play(drop.isHit() ? NewYearSound.GIFT_DROP_SUCCESS : NewYearSound.GIFT_DROP_FAIL, 0.6f, 1.0f);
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
        if (Math.hypot(to[0] - from[0], to[2] - from[2]) > 0.001) {
            double targetHeading = Math.toDegrees(Math.atan2(-(to[0] - from[0]), to[2] - from[2]));
            double turn = Math.IEEEremainder(targetHeading - heading, 360);
            double turnBlend = positioned ? 1 - Math.exp(-Math.max(0, now - lastFrame) / TURN_SMOOTHING_NANOS) : 1;
            heading += turn * turnBlend;
        }
        lastFrame = now;
        positioned = true;
        double modelYaw = heading + view.getModelYaw();
        if (rider != null) {
            double[] riderOffset = view.getRiderOffset();
            double scale = (view.getModel() == null ? 1 : view.getModel().getScale()) / 16;
            // EngineX mirrors world X, so the model's yaw in world coordinates follows V3.rotateY.
            V3 seat = new V3(riderOffset[0], riderOffset[1], riderOffset[2]).rotateY(modelYaw).multiply(scale);
            rider.teleport(x + seat.getX(), y + seat.getY(), z + seat.getZ());
            updateRiderRotation();
        }
        if (model != null) {
            model.setPos(new V3(x, y, z));
            model.setRotation(new V3(0, modelYaw, 0));
        }
        hiddenPlayer.setInvisible(true);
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

    private void createVisuals() {
        positioned = false;
        hiddenPlayer = Enginex.getMinecraft().getPlayer();
        heading = hiddenPlayer.getRotationYaw();
        wasInvisible = hiddenPlayer.isInvisible();
        rider = Enginex.getClientApi().entityProvider().newFakePlayer(hiddenPlayer);
        rider.setNoGravity(true);
        rider.setInvisible(false);
        rider.enableRidingAnimation();
        if (view.getModel() != null) {
            model = WorldCompoundDisplay.createModel(view.getModel());
            model.setInteractive(false);
            model.setEnableFrustumCulling(false);
            model.setWorldRenderDistance(512);
            WorldContext.get().addChild(model);
        }
        frame();
        rider.spawn();
    }

    private void camera(OrientCamera event) {
        if (!active || view == null || hiddenPlayer != Enginex.getMinecraft().getPlayer()) {
            return;
        }
        frame();
        flightCamera.orient(event, new V3(x, y, z), heading, view.getCameraHeight(), view.getCameraSide());
    }

    void clear() {
        flightCamera.clear();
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
        if (hiddenPlayer != null) {
            hiddenPlayer.setInvisible(wasInvisible);
            hiddenPlayer = null;
        }
        active = false;
        view = null;
    }

    @Override
    public void destroy() {
        clear();
    }
}
