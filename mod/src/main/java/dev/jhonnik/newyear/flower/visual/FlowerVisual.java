package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestConstants;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestStatePayload;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.color.palette.Palette;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTickEvent;
import gg.cristalix.enginex.math.MutableV3;
import gg.cristalix.enginex.math.Relative;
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

    private boolean harvesting;
    private double authoritativeProgress;

    private long harvestStartedAt;
    private long remainingHarvestMillis;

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

    public boolean isWithinHarvestDistance() {
        MutableV3 playerPos = Enginex.getGameSettings().getInterpolatedPlayerPos();

        double deltaX = pos.getX() - playerPos.getX();
        double deltaZ = pos.getZ() - playerPos.getZ();

        return deltaX * deltaX + deltaZ * deltaZ <= FlowerHarvestConstants.MAX_DISTANCE_SQUARED;
    }

    public boolean isHarvesting() {
        return harvesting;
    }

    public void applyHarvestState(FlowerHarvestStatePayload payload) {
        authoritativeProgress = Math.max(0.0, Math.min(1.0, payload.getHarvestProgress()));

        if (!payload.isHarvesting()) {
            harvesting = false;
            updateProgressBar();
            return;
        }

        harvesting = true;
        harvestStartedAt = System.currentTimeMillis();
        remainingHarvestMillis = Math.max(1L, payload.getRemainingMillis());

        updateProgressBar();
    }

    private void updateProgressBar() {
        if (data == null) {
            progressBar.setEnabled(false);
            return;
        }

        double harvestProgress = getDisplayedProgress();
        double health = 1.0 - harvestProgress;

        progressBar.setProgressInstant(health);

        long remainingMillis = getRemainingMillis(harvestProgress);
        progressBar.setText(String.format("%.1f сек.", remainingMillis / 1000.0));

        MutableV3 playerPos = Enginex.getGameSettings().getInterpolatedPlayerPos();
        double renderDistance = progressBar.getWorldRenderDistance();

        boolean tooFar = pos.squaredDistance(playerPos) >= renderDistance * renderDistance;

        boolean shouldShow = harvesting || (harvestProgress > 0.0 && harvestProgress < 1.0);

        progressBar.setEnabled(shouldShow && !tooFar);
    }

    private double getDisplayedProgress() {
        if (!harvesting) {
            return authoritativeProgress;
        }

        long elapsedMillis = Math.max(0L, System.currentTimeMillis() - harvestStartedAt);

        double completedPart = Math.min(1.0, (double) elapsedMillis / remainingHarvestMillis);

        return Math.max(0.0, Math.min(1.0, authoritativeProgress + (1.0 - authoritativeProgress) * completedPart));
    }

    private long getRemainingMillis(double harvestProgress) {
        if (harvesting) {
            long elapsedMillis = Math.max(
                    0L,
                    System.currentTimeMillis() - harvestStartedAt
            );

            return Math.max(0L, remainingHarvestMillis - elapsedMillis);
        }

        return Math.max(0L, Math.round(data.getHarvestDurationMillis() * (1.0 - harvestProgress)));
    }

    public void applyData(FlowerVisualData data) {
        boolean modelChanged = this.data == null
                || !Objects.equals(
                this.data.getModelDisplay(),
                data.getModelDisplay()
        );

        this.data = data;
        this.objectId = data.getId();

        if (!harvesting) {
            authoritativeProgress = Math.max(0.0, Math.min(1.0, data.getHarvestProgress()));
        }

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
