package dev.jhonnik.newyear.santa.visual;

import dev.matswuuu.simulator.i18n.SimulatorI18n;
import dev.jhonnik.newyear.i18n.NewYearI18n;
import dev.jhonnik.newyear.santa.SantaEventPhase;
import dev.jhonnik.newyear.NewYearSound;
import dev.xdark.clientapi.resource.ResourceLocation;
import dev.xdark.clientapi.sound.SoundCategory;
import dev.xdark.clientapi.sound.SoundRequest;
import gg.cristalix.enginex.Enginex;
import gg.cristalix.enginex.sound.SoundPlayer;
import dev.jhonnik.newyear.santa.SantaPath;
import dev.matswuuu.simulator.element.WorldCompoundDisplay;
import dev.matswuuu.simulator.util.MessageUtils;
import dev.matswuuu.simulator.util.TimeUtils;
import dev.matswuuu.simulator.util.VisualUtils;
import dev.matswuuu.simulator.visual.VisualObject;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.element.carved.ProgressBar;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public final class SantaVisual extends AbstractElement<SantaVisual> implements VisualObject {

    private static final double MIN_BAR_WIDTH = 56;
    private static final double MAX_BAR_WIDTH = 112;
    private static final double BAR_HEIGHT = 8;
    private static final double LABEL_SCALE = 0.25;

    @Getter
    private SantaVisualData data;

    private WorldBedrockModel model;
    private final ProgressBar progressBar;

    private long receivedAt;
    private long lastFrameAt;
    private boolean positionInitialized;
    private double displayedYaw;
    private String flightSoundSource;

    public void startFlightSound() {
        if (data.getKind() != SantaVisualKind.SLEIGH || flightSoundSource != null) {
            return;
        }
        double[] position = data.getPosition();
        flightSoundSource = SoundPlayer.play(SoundRequest.Builder.builder()
                .location(ResourceLocation.of("http", NewYearSound.SANTA_FLIGHT))
                .category(SoundCategory.CUSTOM)
                .volume(0.6f)
                .pitch(1.0f)
                .repeating(true)
                .attenuationType(SoundRequest.AttenuationType.LINEAR)
                .posX((float) position[0])
                .posY((float) position[1])
                .posZ((float) position[2])
                .build());
    }

    public void stopFlightSound() {
        if (flightSoundSource != null) {
            SoundPlayer.stop(flightSoundSource);
            flightSoundSource = null;
        }
    }

    public SantaVisual(SantaVisualData data) {
        setOrigin(new V3(0.5, 0, 0.5));

        progressBar = new ProgressBar()
                .setWorldRenderDistance(32)
                .setSize(new V3(MIN_BAR_WIDTH, BAR_HEIGHT))
                .setOriginAndAlign(new V3(0.5, 0.5, 0.5))
                .setCarveSize(0.5)
                .setOutline(2);

        progressBar.setAutoTextOnTimer(false);
        progressBar.getBar().setPosZ(-0.02);
        progressBar.getTextElement()
                .setScale(LABEL_SCALE)
                .setPosZ(-0.04);

        VisualUtils.registerRotation(progressBar);

        addChild(progressBar);

        registerEvent(
                PreTransformEvent.class,
                event -> {
                    updatePosition();
                    updateProgressBar();
                }
        );

        applyData(data);
    }

    public void applyData(SantaVisualData updated) {
        boolean modelChanged = data == null || !Objects.equals(data.getModelDisplay(), updated.getModelDisplay());

        data = updated;
        receivedAt = System.currentTimeMillis();

        ModelDisplay display = data.getModelDisplay();

        if (!positionInitialized || data.getKind() != SantaVisualKind.SLEIGH) {
            setPos(MessageUtils.from(data.getPosition()));
            displayedYaw = data.getRotation()[1];
            positionInitialized = true;
        }

        double[] size = display.getSize();

        setSize(MessageUtils.from(size != null && size.length == 3 ? size : new double[]{1, 1, 1}));

        if (modelChanged) {
            if (model != null) {
                removeChild(model);
            }

            model = WorldCompoundDisplay.createModel(display);
            model.setAlign(new V3(0.5, 0, 0.5));
            addChild(model);
        }

        model.setEnabled(data.isModelVisible());
        model.setScale(display.getScale() * data.getModelScale());

        double[] modelPosition = display.getPos();

        model.setPos(MessageUtils.from(modelPosition == null ? new double[0] : modelPosition));

        double[] rotation = data.getRotation();
        double[] offset = display.getRotation();

        model.setRotation(new V3(
                rotation[0] + component(offset, 0),
                displayedYaw + component(offset, 1),
                rotation[2] + component(offset, 2)
        ));

        updateProgressBar();
    }

    private void updateProgressBar() {
        if (data == null || data.getKind() != SantaVisualKind.BAG) {
            progressBar.setEnabled(false);
            return;
        }

        boolean cooldown = data.getPhase() == SantaEventPhase.COOLDOWN;

        progressBar.setEnabled(data.isModelVisible() || cooldown);

        progressBar.setPos(new V3(0, -data.getProgressOffsetY() * 16, 0));

        if (cooldown) {
            long elapsed = Math.max(0, System.currentTimeMillis() - receivedAt);

            long remaining = Math.max(0, data.getRemainingPhaseMillis() - elapsed);

            long duration = data.getPhaseDurationMillis();

            progressBar.setProgressInstant(duration > 0 ? Math.min(1.0, (double) remaining / duration) : 0);

            long seconds = remaining / 1000 + (remaining % 1000 == 0 ? 0 : 1);

            updateProgressLabel(
                    seconds > 0
                            ? SimulatorI18n.of(NewYearI18n.SANTA_SANTA_VISUAL_NEXT_BAG_IN, TimeUtils.formatDuration(TimeUnit.SECONDS,seconds))
                            : NewYearI18n.SANTA_SANTA_VISUAL_BAG_APPEARING
            );

            return;
        }

        progressBar.setProgressInstant(
                data.getTarget() > 0 ? Math.min(1.0, (double) data.getProgress() / data.getTarget()) : 0
        );

        if (data.getPhase() == SantaEventPhase.LAUNCHING) {
            updateProgressLabel(NewYearI18n.SANTA_SANTA_VISUAL_SANTA_DEPARTING);
        } else {
            updateProgressLabel(data.getProgress() + " / " + data.getTarget());
        }
    }

    private void updateProgressLabel(String value) {
        Text label = progressBar.getTextElement();
        if (!value.equals(label.getValue())) {
            progressBar.setText(value);
        }

        double padding = 8;
        double textWidth = Math.max(1, label.getSizeX());
        double width = Math.max(MIN_BAR_WIDTH, Math.min(MAX_BAR_WIDTH, textWidth * LABEL_SCALE + padding));
        double scale = Math.min(LABEL_SCALE, (width - padding) / textWidth);
        scale = Math.min(scale, (BAR_HEIGHT - 3) / Math.max(1, label.getSizeY()));

        progressBar.setSize(new V3(width, BAR_HEIGHT));
        label.setScale(scale);
    }

    private void updatePosition() {
        long now = System.currentTimeMillis();

        long duration = data.getRemainingMovementMillis();

        double fraction = duration > 0
                ? Math.max(0, Math.min(1.0, (double) (now - receivedAt) / duration))
                : 1.0;

        double[] targetPosition = data.getPosition().clone();
        double targetYaw = data.getRotation()[1];

        if (data.getPathPoints() != null) {
            double progress = data.getPathProgress() + (1 - data.getPathProgress()) * fraction;

            targetPosition = SantaPath.position(data.getPathPoints(), progress);

            targetYaw = SantaPath.yaw(data.getPathPoints(), progress, (float) targetYaw);
        } else if (duration > 0) {
            double[] start = data.getPosition();
            double[] target = data.getTargetPosition();

            for (int i = 0; i < 3; i++) {
                targetPosition[i] =
                        start[i] + (target[i] - start[i]) * fraction;
            }
        }

        if (data.getKind() != SantaVisualKind.SLEIGH) {
            setPos(MessageUtils.from(targetPosition));
            return;
        }

        double elapsedSeconds = lastFrameAt == 0 ? 0 : Math.min(0.1D, Math.max(0, now - lastFrameAt) / 1000.0D);

        lastFrameAt = now;

        double blend = 1 - Math.exp(-elapsedSeconds / 0.10D);

        setPos(new V3(
                pos.getX() + (targetPosition[0] - pos.getX()) * blend,
                pos.getY() + (targetPosition[1] - pos.getY()) * blend,
                pos.getZ() + (targetPosition[2] - pos.getZ()) * blend
        ));

        if (flightSoundSource != null) {
            Enginex.getClientApi().soundHandler().setPosition(flightSoundSource,
                    (float) pos.getX(), (float) pos.getY(), (float) pos.getZ());
        }

        double angleDifference = ((targetYaw - displayedYaw) % 360 + 540) % 360 - 180;

        double rotationBlend = 1 - Math.exp(-elapsedSeconds / 0.30D);
        double rotationStep = angleDifference * rotationBlend;

        double maxRotationStep = 100.0D * elapsedSeconds;

        displayedYaw += Math.max(-maxRotationStep, Math.min(maxRotationStep, rotationStep));

        double[] rotation = data.getRotation();
        double[] offset = data.getModelDisplay().getRotation();

        model.setRotation(new V3(
                rotation[0] + component(offset, 0),
                displayedYaw + component(offset, 1),
                rotation[2] + component(offset, 2)
        ));
    }

    private static double component(double[] values, int index) {
        return values != null && values.length > index ? values[index] : 0;
    }

    @Override
    public SantaVisual setSize(V3 size) {
        setRenderSize(new V3(size.getX(), size.getY(), size.getZ()).multiply(16));

        return super.setSize(size);
    }

    @Override
    public UUID getObjectId() {
        return data.getId();
    }

    @Override
    public void render(
            double partialTicks,
            double mouseX,
            double mouseY
    ) {
    }
}
