package dev.jhonnik.newyear.gift.delivery;

import dev.jhonnik.newyear.gift.Gift;
import dev.matswuuu.simulator.Bean;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import dev.xdark.clientapi.event.render.FirstPersonItemRender;
import dev.xdark.clientapi.opengl.GlStateManager;
import dev.xdark.clientapi.render.bedrock.BedrockModel;
import dev.xdark.clientapi.render.bedrock.BedrockRenderController;
import gg.cristalix.enginex.Enginex;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;

public final class GiftHeldRenderer
        implements Bean, BedrockRenderController {

    private static final double APPEAR_SECONDS = 0.18;

    private static final double HAND_X = 0.48;
    private static final double HAND_Y = -0.42;
    private static final double HAND_Z = -0.95;

    private static final double MODEL_SCALE = 0.65 / 16.0;

    private final GiftSelectionManager selectionManager;

    private BedrockModel model;
    private ModelDisplay display;
    private UUID giftId;
    private UUID renderId = UUID.randomUUID();

    private long appearedAt;

    private double chargeProgress;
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
    }

    private void render(FirstPersonItemRender event) {
        Gift gift = selectionManager.getSelectedGift();

        if (Enginex.getMinecraft().getPlayer() == null || gift == null || gift.getDisplay() == null || !gift.getDisplay().isValid()) {
            clearModel();
            return;
        }

        updateModel(gift);

        if (model == null) {
            return;
        }

        event.setCancelled(true);

        if (hidden) {
            return;
        }

        double elapsed = (System.nanoTime() - appearedAt) / 1_000_000_000.0;

        double progress = Math.max(0.0, Math.min(1.0, elapsed / APPEAR_SECONDS));

        double appear = 1.0 - Math.pow(1.0 - progress, 3.0);
        double charge = chargeProgress;

        GlStateManager.pushMatrix();

        try {
            GlStateManager.translate(
                    HAND_X,
                    HAND_Y - (1.0 - appear) * 0.35 - charge * 0.05,
                    HAND_Z + charge * 0.14
            );

            GlStateManager.rotate((float) (-8.0 - charge * 12.0), 1, 0, 0);

            GlStateManager.rotate(-20, 0, 1, 0);
            GlStateManager.rotate(-5, 0, 0, 1);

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

    public void setChargeProgress(double value) {
        chargeProgress = Double.isFinite(value) ? Math.max(0.0, Math.min(1.0, value)) : 0.0;
    }

    public void setHidden(boolean hidden) {
        this.hidden = hidden;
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
        chargeProgress = 0;
        hidden = false;
    }
}