package dev.jhonnik.newyear.ui;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.CompoundDisplay;
import dev.matswuuu.simulator.game.GameObject;
import dev.matswuuu.simulator.visual.display.Display;
import gg.cristalix.enginex.element.AbstractElement;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.event.tick.PreRenderEvent;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import lombok.Getter;

@Getter
public class ItemSpinElement extends AbstractElement<ItemSpinElement> {

    private static final double DEFAULT_ROTATION_SPEED = 18;

    private final Image spinImage;
    private final CompoundDisplay display;

    private double rotationSpeed = DEFAULT_ROTATION_SPEED;
    private long lastFrame = System.nanoTime();

    public ItemSpinElement(double imageSize, double displaySize) {
        spinImage = new Image(SimulatorTexture.SPIN)
                .setSize(new V3(imageSize, imageSize))
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false);
        spinImage.registerEvent(PreRenderEvent.class, event -> {
            long now = System.nanoTime();
            double delta = (now - lastFrame) / 1_000_000_000.0;
            lastFrame = now;
            spinImage.addRotation(0, 0, delta * rotationSpeed);
        });

        display = new CompoundDisplay()
                .setSize(new V3(displaySize, displaySize))
                .setOriginAndAlign(Relative.CENTER)
                .setInteractive(false);

        setSize(new V3(imageSize, imageSize));
        addChild(spinImage, display);
    }

    public ItemSpinElement apply(GameObject object) {
        display.apply(object);
        return this;
    }

    public ItemSpinElement apply(Display value) {
        display.apply(value);
        return this;
    }

    public ItemSpinElement setRotationSpeed(double degreesPerSecond) {
        this.rotationSpeed = degreesPerSecond;
        return this;
    }

    @Override
    public void render(double partialTicks, double mouseX, double mouseY) {

    }

}
