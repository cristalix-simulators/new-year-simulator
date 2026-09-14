package dev.jhonnik.newyear.flower.visual;

import dev.jhonnik.newyear.flower.FlowerVisualData;
import dev.jhonnik.newyear.flower.harvest.FlowerHarvestConstants;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import gg.cristalix.enginex.Enginex;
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
    private boolean harvesting;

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

        progressBar.getBar()
                .setPosZ(-0.02);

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

    private void updateProgressBar() {
        if (data == null) {
            progressBar.setEnabled(false);
            return;
        }

        double harvestProgress = Math.max(0, Math.min(1, data.getHarvestProgress()));
        double health = 1 - harvestProgress;

        progressBar.setProgressInstant(health);
        double remainingSeconds = data.getHarvestDurationMillis() * health / 1000.0;

        progressBar.setText(String.format("%.1f сек.", remainingSeconds));

        MutableV3 playerPos = Enginex.getGameSettings().getInterpolatedPlayerPos();
        double renderDistance = progressBar.getWorldRenderDistance();

        boolean tooFar = pos.squaredDistance(playerPos) >= renderDistance * renderDistance;

        boolean shouldShow = harvesting || (harvestProgress > 0 && harvestProgress < 1);

        progressBar.setEnabled(shouldShow && !tooFar);
    }

    public void setHarvesting(boolean harvesting) {
        this.harvesting = harvesting;
        updateProgressBar();
    }

    public void applyData(FlowerVisualData data) {
        boolean modelChanged = this.data == null
                || !Objects.equals(this.data.getModelDisplay(), data.getModelDisplay());

        this.data = data;
        this.objectId = data.getId();

        setPos(MessageUtils.from(data.getPosition()));
        setRotation(MessageUtils.from(data.getRotation()));
        setSize(MessageUtils.from(data.getSize()));

        if (modelChanged) {
            if (model != null) {
                removeChild(model);
            }

            model = WorldCompoundDisplay.createModel(data.getModelDisplay());
            model.setAlign(new V3(0.5, 0, 0.5));

            addChild(model);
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
