package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.attack.FlowerAttackConstants;
import dev.jhonnik.newyear.flower.attack.FlowerAttackStatePayload;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.number.BigNumber;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Objects;
import java.util.UUID;

public class FlowerVisual extends AbstractElement<FlowerVisual> implements VisualObject {

    private UUID objectId;
    private WorldBedrockModel model;

    @Getter
    private FlowerVisualData data;

    private final ProgressBar progressBar;

    private boolean attacking;
    private long hitCooldownMillis;
    private long nextHitAt;

    public FlowerVisual(FlowerVisualData data) {
        setOrigin(new V3(0.5, 0, 0.5));

        progressBar = new ProgressBar()
                .setWorldRenderDistance(10)
                .setSize(new V3(36, 5))
                .setPos(new V3(0, -30, 0))
                .setOriginAndAlign(new V3(0.5, 0.5, 0.5))
                .setCarveSize(0.5)
                .setOutline(2)
                .setEnabled(false);

        progressBar.getBar().setPosZ(-0.02);

        progressBar.getTextElement()
                .setScale(0.22)
                .setPosZ(-0.04);

        VisualUtils.registerRotation(progressBar);

        progressBar.registerEvent(
                PreTickEvent.class,
                event -> updateProgressBar()
        );

        applyData(data);
        addChild(progressBar);
    }

    public boolean isWithinAttackDistance() {
        MutableV3 playerPos = Enginex.getGameSettings().getInterpolatedPlayerPos();

        return pos.squaredDistance(playerPos) <= FlowerAttackConstants.MAX_DISTANCE_SQUARED;
    }

    public void applyAttackState(FlowerAttackStatePayload payload) {
        attacking = payload.isAttacking();
        hitCooldownMillis = payload.getTotalCooldownMillis();
        nextHitAt = System.currentTimeMillis() + payload.getRemainingCooldownMillis();
        data.setHealth(payload.getHealth());
        data.setMaxHealth(payload.getMaxHealth());
        updateProgressBar();
    }

    /**
     * Share of the cooldown before the next hit that has already passed, zero while not attacked.
     */
    double getHitProgress() {
        if (!attacking || hitCooldownMillis <= 0) {
            return 0;
        }
        double remaining = nextHitAt - System.currentTimeMillis();
        return Math.max(0, Math.min(1, 1 - remaining / hitCooldownMillis));
    }

    private void updateProgressBar() {
        if (data == null || data.getMaxHealth() == null
                || data.getMaxHealth().lessThanOrEqual(BigNumber.ZERO)) {
            progressBar.setEnabled(false);
            return;
        }
        BigNumber health = data.getHealth().clamp(BigNumber.ZERO, data.getMaxHealth());
        double ratio = Math.max(0.0, Math.min(1.0, health.divide(data.getMaxHealth()).toDouble()));
        progressBar.setProgressInstant(ratio);
        progressBar.getBar().setColor(Palette.RED.lerpHSB(Palette.GREEN, ratio));
        progressBar.setText(health.getFormatted() + " / " + data.getMaxHealth().getFormatted());

        MutableV3 playerPos = Enginex.getGameSettings().getInterpolatedPlayerPos();
        double renderDistance = progressBar.getWorldRenderDistance();
        boolean tooFar = pos.squaredDistance(playerPos) >= renderDistance * renderDistance;
        boolean shouldShow = attacking || health.lessThan(data.getMaxHealth());
        progressBar.setEnabled(shouldShow && !tooFar);
    }

    public void applyData(FlowerVisualData data) {
        boolean modelChanged = this.data == null
                || !Objects.equals(
                this.data.getModelDisplay(),
                data.getModelDisplay()
        );

        this.data = data;
        this.objectId = data.getId();

        setPos(MessageUtils.from(data.getPosition()));
        setRotation(new V3(0, 0, 0));
        setSize(MessageUtils.from(data.getSize()));

        if (modelChanged) {
            if (model != null) {
                removeChild(model);
            }

            model = WorldCompoundDisplay.createModel(data.getModelDisplay());
            model.setAlign(new V3(0.5, 0, 0.5));

            addChild(model);
        }

        if (model != null) {
            model.setRotation(MessageUtils.from(data.getRotation()));
        }

        updateProgressBar();
    }

    @Override
    public FlowerVisual setSize(V3 size) {
        setRenderSize(new V3(size.getX(), size.getY(), size.getZ()).multiply(16));

        return super.setSize(size);
    }

    @Override
    public UUID getObjectId() {
        return objectId;
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {
    }
}
