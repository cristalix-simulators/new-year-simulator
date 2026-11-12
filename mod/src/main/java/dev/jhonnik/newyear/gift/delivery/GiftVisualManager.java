package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.player.NewYearPlayerSettings;
import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.message.MessageService;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.entity.Entity;
import dev.xdark.clientapi.entity.EntityPlayer;
import dev.xdark.clientapi.event.lifecycle.GameTickPre;
import dev.xdark.clientapi.event.render.EntityHeldItemRender;
import dev.xdark.clientapi.event.render.PlayerModelPose;
import dev.xdark.clientapi.render.model.ModelPartPose;
import dev.xdark.clientapi.util.EnumHandSide;
import dev.xdark.clientapi.world.World;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class GiftVisualManager implements Bean {
    private static final long STALE_NANOS = 1_000_000_000L;
    private final Map<UUID, Visual> visuals = new HashMap<>();
    private final Map<UUID, Gesture> gestures = new HashMap<>();
    private final GiftSelectionManager selectionManager;
    private final GiftHeldRenderer heldRenderer;
    private Visual localVisual;
    private boolean enabled;
    private boolean active;
    private World world;

    public GiftVisualManager(GiftSelectionManager selectionManager, GiftHeldRenderer heldRenderer) {
        this.selectionManager = selectionManager;
        this.heldRenderer = heldRenderer;
    }

    @Override
    public void init() {
        active = true;
        MessageService.registerListener(GiftVisualPayload.class, GiftVisualPayload.CHANNEL,
                payload -> Enginex.getMinecraft().execute(() -> accept(payload)));
        MessageService.registerListener(NewYearPlayerSettings.class, NewYearPlayerSettings.REFRESH_CHANNEL,
                settings -> Enginex.getMinecraft().execute(() -> applySettings(settings)));
        Enginex.registerEvent(GameTickPre.class, event -> tick());
        Enginex.registerEvent(PlayerModelPose.class, this::pose);
        Enginex.registerEvent(EntityHeldItemRender.class, event -> {
            if (!(event.getEntity() instanceof EntityPlayer)) return;
            EntityPlayer player = (EntityPlayer) event.getEntity();
            Visual visual = visuals.get(player.getUniqueID());
            Gesture gesture = gestures.get(player.getUniqueID());
            if (allowed(player) && ((visual != null && visual.held()) || (gesture != null && gesture.active()))
                    && event.isRight() == (player.getPrimaryHand() == EnumHandSide.RIGHT)) {
                event.setCancelled(true);
            }
        });
    }

    private void applySettings(NewYearPlayerSettings settings) {
        if (!active) return;
        enabled = settings != null && !settings.isHidePlayers() && settings.isShowOtherGiftThrows();
        if (!enabled) clear();
    }

    private boolean allowed(EntityPlayer player) {
        EntityPlayer local = Enginex.getMinecraft().getPlayer();
        return enabled && local != null && player.getWorld() == Enginex.getMinecraft().getWorld()
                && !player.getUniqueID().equals(local.getUniqueID()) && player.isEntityAlive()
                && !player.isInvisibleToPlayer(local);
    }

    private EntityPlayer entity(GiftVisualPayload.View view) {
        World current = Enginex.getMinecraft().getWorld();
        Entity entity = current == null ? null : current.getEntity(view.getEntityId());
        return entity instanceof EntityPlayer && view.getPlayerId().equals(entity.getUniqueID())
                && allowed((EntityPlayer) entity) ? (EntityPlayer) entity : null;
    }

    private void accept(GiftVisualPayload payload) {
        if (!active || !enabled || payload == null || payload.getPlayers() == null) return;
        checkWorld();
        Set<UUID> present = new HashSet<>();
        for (GiftVisualPayload.View view : payload.getPlayers()) {
            if (view == null || view.getPlayerId() == null || view.getDisplay() == null
                    || !view.getDisplay().isValid()
                    || (view.getAttemptId() != null && view.getSettings() == null)) continue;
            EntityPlayer local = Enginex.getMinecraft().getPlayer();
            if (local == null || view.getPlayerId().equals(local.getUniqueID())) continue;
            present.add(view.getPlayerId());
            Visual visual = visuals.get(view.getPlayerId());
            if (visual == null || !Objects.equals(visual.display, view.getDisplay())) {
                if (visual != null) remove(visual);
                visual = new Visual(view, false);
                visuals.put(view.getPlayerId(), visual);
                WorldContext.add(visual);
            } else {
                visual.update(view);
            }
            if (view.getAttemptId() != null && view.getFlightTicks() / 20.0 < GiftThrowAnimation.DURATION) {
                Gesture old = gestures.get(view.getPlayerId());
                if (old == null || !old.attemptId.equals(view.getAttemptId())) {
                    gestures.put(view.getPlayerId(), new Gesture(view));
                }
            }
        }
        Iterator<Map.Entry<UUID, Visual>> iterator = visuals.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Visual> entry = iterator.next();
            if (!present.contains(entry.getKey())) {
                remove(entry.getValue());
                iterator.remove();
            }
        }
    }

    private void checkWorld() {
        World current = Enginex.getMinecraft().getWorld();
        if (world != current) {
            clear();
            removeLocal();
            world = current;
        }
    }

    private void tick() {
        if (!active) return;
        checkWorld();
        updateLocal();
        long now = System.nanoTime();
        Iterator<Visual> iterator = visuals.values().iterator();
        while (iterator.hasNext()) {
            Visual visual = iterator.next();
            if (now - visual.receivedAt > STALE_NANOS) {
                remove(visual);
                iterator.remove();
            } else {
                visual.position();
            }
        }
        gestures.values().removeIf(gesture -> !gesture.active());
    }

    private void updateLocal() {
        EntityPlayer player = Enginex.getMinecraft().getPlayer();
        Gift gift = selectionManager.getSelectedGift();
        if (player == null || !heldRenderer.isGiftVisible()) {
            removeLocal();
            return;
        }
        GiftVisualPayload.View view = new GiftVisualPayload.View();
        view.setPlayerId(player.getUniqueID());
        view.setEntityId(player.getEntityId());
        view.setDisplay(gift.getDisplay());
        view.setCharge(heldRenderer.getChargeProgress());
        if (localVisual == null || !Objects.equals(localVisual.display, view.getDisplay())) {
            removeLocal();
            localVisual = new Visual(view, true);
            WorldContext.add(localVisual);
        } else localVisual.update(view);
    }

    private void removeLocal() {
        if (localVisual != null) {
            remove(localVisual);
            localVisual = null;
        }
    }

    private void pose(PlayerModelPose event) {
        if (!(event.getEntity() instanceof EntityPlayer)) return;
        EntityPlayer player = (EntityPlayer) event.getEntity();
        if (!allowed(player)) return;
        Visual visual = visuals.get(player.getUniqueID());
        Gesture gesture = gestures.get(player.getUniqueID());
        if ((gesture == null || !gesture.active()) && (visual == null || !visual.held())) return;
        ModelPartPose arm = player.getPrimaryHand() == EnumHandSide.LEFT
                ? event.getPose().getLeftArm() : event.getPose().getRightArm();
        float rest = visual != null && visual.held()
                ? GiftThrowAnimation.held(visual.charge()) : arm.getRotateAngleX();
        arm.setRotateAngleX(gesture != null && gesture.active() ? gesture.pitch(rest) : rest);
        arm.setRotateAngleY(0);
    }

    private static void remove(Visual visual) {
        WorldContext.remove(visual);
        if (visual.getModel() != null) visual.getModel().resetContext(visual.getRenderId());
    }

    private void clear() {
        for (Visual visual : visuals.values()) remove(visual);
        visuals.clear();
        gestures.clear();
    }

    @Override
    public void destroy() {
        active = false;
        enabled = false;
        clear();
        removeLocal();
        world = null;
    }

    private static final class Gesture {
        private final UUID attemptId;
        private final double power;
        private final long startedAt;

        private Gesture(GiftVisualPayload.View view) {
            attemptId = view.getAttemptId();
            power = view.getPower();
            startedAt = System.nanoTime() - (long) (view.getFlightTicks() * 50_000_000);
        }

        private double seconds() {
            return (System.nanoTime() - startedAt) / 1_000_000_000.0;
        }

        private boolean active() {
            return seconds() < GiftThrowAnimation.DURATION;
        }

        private float pitch(float rest) {
            return GiftThrowAnimation.released(power, seconds(), rest);
        }
    }

    private final class Visual extends WorldBedrockModel {
        private final ModelDisplay display;
        private final boolean local;
        private GiftVisualPayload.View view;
        private long receivedAt;

        private Visual(GiftVisualPayload.View view, boolean local) {
            super(view.getDisplay().getPath());
            this.local = local;
            display = view.getDisplay().copy();
            setInteractive(false);
            setWorldRenderDistance(128);
            setEnableFrustumCulling(false);
            setOrigin(new V3());
            setSize(new V3());
            setScale(display.getScale() * 0.65);
            if (display.getAnimation() != null) setAnimation(display.getAnimation());
            update(view);
            registerEvent(PreTransformEvent.class, event -> position());
        }

        private void update(GiftVisualPayload.View view) {
            this.view = view;
            receivedAt = System.nanoTime();
            position();
        }

        private boolean held() {
            return view.getAttemptId() == null;
        }

        private double charge() {
            if (local) return heldRenderer.getChargeProgress();
            double extra = view.getSettings() == null || view.getSettings().getChargeTicks() <= 0 ? 0
                    : (System.nanoTime() - receivedAt) / 50_000_000.0 / view.getSettings().getChargeTicks();
            return GiftThrowAnimation.clamp(view.getCharge() + extra);
        }

        private void position() {
            EntityPlayer owner = local ? Enginex.getMinecraft().getPlayer() : entity(view);
            if (local && (!heldRenderer.isGiftVisible() || Enginex.getGameSettings().getThirdPersonView() == 0)) owner = null;
            Gesture gesture = gestures.get(view.getPlayerId());
            if (held() && gesture != null && gesture.active()) owner = null;
            setEnabled(owner != null);
            if (owner == null) return;
            if (!held()) {
                double ticks = Math.min(view.getSettings().getMaxFlightTicks(),
                        view.getFlightTicks() + (System.nanoTime() - receivedAt) / 50_000_000.0);
                double vy = view.getVelocityY() - view.getSettings().getGravity() * ticks;
                setPos(new V3(GiftThrowMath.position(view.getX(), view.getVelocityX(), ticks),
                        GiftThrowMath.positionY(view.getY(), view.getVelocityY(), view.getSettings().getGravity(), ticks),
                        GiftThrowMath.position(view.getZ(), view.getVelocityZ(), ticks)));
                setRotation(new V3(-Math.toDegrees(Math.atan2(vy, Math.hypot(view.getVelocityX(), view.getVelocityZ()))) * 0.35,
                        Math.toDegrees(Math.atan2(-view.getVelocityX(), view.getVelocityZ())) + ticks * 0.7,
                        Math.sin(ticks * 0.12) * 6));
                return;
            }
            double partial = Enginex.getRenderPartialTicks();
            double yaw = owner.getPrevRenderYawOffset();
            double deltaYaw = (owner.getRenderYawOffset() - yaw) % 360;
            if (deltaYaw > 180) deltaYaw -= 360;
            if (deltaYaw < -180) deltaYaw += 360;
            yaw += deltaYaw * partial;
            double radians = Math.toRadians(yaw);
            double side = owner.getPrimaryHand() == EnumHandSide.LEFT ? -1 : 1;
            float pitch = GiftThrowAnimation.held(charge());
            double reach = -Math.sin(pitch) * 0.65;
            setPos(new V3(owner.getPrevX() + (owner.getX() - owner.getPrevX()) * partial
                            - Math.cos(radians) * side * 0.31 - Math.sin(radians) * reach,
                    owner.getPrevY() + (owner.getY() - owner.getPrevY()) * partial
                            + (owner.isSneaking() ? 1.25 : 1.45) - Math.cos(pitch) * 0.65,
                    owner.getPrevZ() + (owner.getZ() - owner.getPrevZ()) * partial
                            - Math.sin(radians) * side * 0.31 + Math.cos(radians) * reach));
            setRotation(new V3(Math.toDegrees(pitch) + 35, -yaw, -5 * side));
        }

        @Override
        public String getForceTexture() {
            return display == null ? null : display.getTexturePath();
        }
    }
}
