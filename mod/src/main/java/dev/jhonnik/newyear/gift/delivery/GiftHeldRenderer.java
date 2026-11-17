package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.Gift;
import dev.jhonnik.newyear.gift.sleigh.SleighManager;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.entity.EntityPlayerSP;
import dev.xdark.clientapi.event.render.EntityHeldItemRender;
import dev.xdark.clientapi.event.render.FirstPersonItemRender;
import dev.xdark.clientapi.event.render.PlayerModelPose;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.bedrock.BedrockModel;
import dev.xdark.clientapi.render.bedrock.BedrockRenderController;
import dev.xdark.clientapi.render.model.ModelPartPose;
import dev.xdark.clientapi.util.EnumHandSide;
import gg.cristalix.enginex.Enginex;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleSupplier;

public final class GiftHeldRenderer
        implements Bean, BedrockRenderController {

    private static final double APPEAR_SECONDS = 0.18;

    private static final double MODEL_SCALE = 0.65 / 16.0;

    private final GiftSelectionManager selectionManager;

    private BedrockModel model;
    private ModelDisplay display;
    private UUID giftId;
    private UUID renderId = UUID.randomUUID();

    private long appearedAt;

    private DoubleSupplier chargeSource = () -> 0;
    private long thrownAt;
    private double throwPower;
    private boolean hidden;

    public GiftHeldRenderer(GiftSelectionManager selectionManager) {
        this.selectionManager = selectionManager;
    }

    @Override
    public void init() {
        Enginex.registerEvent(
                FirstPersonItemRender.class,
                this::render
        );
        Enginex.registerEvent(PlayerModelPose.class, event -> {
            EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
            if (player == null || !player.getUniqueID().equals(event.getEntity().getUniqueID()) || !hasArmPose()) return;
            ModelPartPose arm = player.getPrimaryHand() == EnumHandSide.LEFT
                    ? event.getPose().getLeftArm() : event.getPose().getRightArm();
            Gift gift = selectionManager.getSelectedGift();
            float rest = !hidden && gift != null ? GiftThrowAnimation.held(getChargeProgress()) : arm.getRotateAngleX();
            arm.setRotateAngleX(armPitch(rest));
            arm.setRotateAngleY(0);
        });
        Enginex.registerEvent(EntityHeldItemRender.class, event -> {
            EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
            if (player != null && player.getUniqueID().equals(event.getEntity().getUniqueID()) && hasArmPose()
                    && event.isRight() == (player.getPrimaryHand() == EnumHandSide.RIGHT)) event.setCancelled(true);
        });
    }

    private void render(FirstPersonItemRender event) {
        Gift gift = selectionManager.getSelectedGift();
        EntityPlayerSP player = Enginex.getMinecraft().getPlayer();
        boolean validGift = gift != null && gift.getDisplay() != null && gift.getDisplay().isValid();
        if (player == null || (!validGift && !isThrowing())) {
            clearModel();
            return;
        }
        if (validGift) updateModel(gift);
        else clearModel();

        event.setCancelled(true);

        if (hidden && !isThrowing()) {
            return;
        }
        float pitch = firstPersonPitch(armPitch(GiftThrowAnimation.held(0)));
        if (!hidden && !isThrowing() && model != null) {
            renderGift(event, player, pitch);
        }
        if (!player.isInvisible()) GiftArmRenderer.render(player, pitch);
    }

    private void renderGift(FirstPersonItemRender event, EntityPlayerSP player, float pitch) {
        double elapsed = (System.nanoTime() - appearedAt) / 1_000_000_000.0;

        double progress = Math.max(0.0, Math.min(1.0, elapsed / APPEAR_SECONDS));

        double appear = 1.0 - Math.pow(1.0 - progress, 3.0);
        double side = player.getPrimaryHand() == EnumHandSide.LEFT ? -1 : 1;

        GlStateManager.pushMatrix();

        try {
            double charge = Math.max(0.0, Math.min(1.0, (-pitch - 1.90) / 0.25));

            GlStateManager.translate(
                    side * 0.36,
                    -0.32 + charge * 0.12 - (1.0 - appear) * 0.20,
                    -0.90 - charge * 0.04 - 0.06
            );

            GlStateManager.rotate(
                    (float) (-8.0 - Math.toDegrees(pitch - firstPersonPitch(GiftThrowAnimation.held(0)))),
                    1, 0, 0
            );

            GlStateManager.rotate((float) (-20 * side), 0, 1, 0);
            GlStateManager.rotate((float) (-5 * side), 0, 0, 1);

            double scale = MODEL_SCALE * display.getScale();

            GlStateManager.scale(scale, scale, scale);

            GlStateManager.scale(1.0, -1.0, -1.0);

            model.render(this, event.getPartialTicks());
        } finally {
            GlStateManager.popMatrix();
        }
    }

    private void updateModel(Gift gift) {
        ModelDisplay nextDisplay = gift.getDisplay();

        if (Objects.equals(giftId, gift.getId()) && Objects.equals(display, nextDisplay)) {
            return;
        }

        clearModel();

        giftId = gift.getId();
        display = nextDisplay.copy();
        renderId = UUID.randomUUID();

        model = Enginex.getModelManager().loadModel(display.getPath());

        appearedAt = System.nanoTime();
    }

    public void setChargeSource(DoubleSupplier chargeSource) {
        this.chargeSource = chargeSource;
    }

    public void playThrow(double power) {
        throwPower = GiftThrowAnimation.clamp(power);
        thrownAt = System.nanoTime();
        hidden = true;
    }

    public void cancelAnimation() {
        thrownAt = 0;
    }

    private boolean isThrowing() {
        return thrownAt != 0 && (System.nanoTime() - thrownAt) / 1_000_000_000.0 < GiftThrowAnimation.DURATION;
    }

    private boolean hasArmPose() {
        return isThrowing() || isGiftVisible();
    }

    public boolean isGiftVisible() {
        if (SleighManager.isFlying()) return false;
        Gift gift = selectionManager.getSelectedGift();
        return !hidden && !isThrowing() && gift != null && gift.getDisplay() != null && gift.getDisplay().isValid();
    }

    public double getChargeProgress() {
        return GiftThrowAnimation.clamp(chargeSource.getAsDouble());
    }

    private float armPitch(float rest) {
        return isThrowing()
                ? GiftThrowAnimation.released(throwPower, (System.nanoTime() - thrownAt) / 1_000_000_000.0, rest)
                : GiftThrowAnimation.held(getChargeProgress());
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
    }

    private static float firstPersonPitch(float pitch) {
        double progress = GiftThrowAnimation.clamp(
                (GiftThrowAnimation.held(0) - pitch)
                        / (GiftThrowAnimation.held(0) - GiftThrowAnimation.held(1))
        );

        return (float) (-1.90 - 0.25 * progress);
    }

    @Override
    public UUID getRenderId() {
        return renderId;
    }

    @Override
    public String getAnimation(Set<String> animations) {
        String animation = display == null ? null : display.getAnimation();

        return animation != null && animations.contains(animation) ? animation : "idle";
    }

    @Override
    public String getForceTexture() {
        return display == null ? null : display.getTexturePath();
    }

    private void clearModel() {
        if (model != null) {
            model.resetContext(renderId);
        }

        model = null;
        display = null;
        giftId = null;
        appearedAt = 0;
    }

    @Override
    public void destroy() {
        clearModel();
        cancelAnimation();
        hidden = false;
    }
}
