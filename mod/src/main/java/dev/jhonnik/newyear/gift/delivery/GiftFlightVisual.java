package dev.jhonnik.newyear.gift.delivery;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;

public final class GiftFlightVisual extends WorldBedrockModel {

    private final GiftThrowStatePayload launch;
    private final ModelDisplay display;

    private final long appearedAt = System.nanoTime();

    public GiftFlightVisual(GiftThrowStatePayload launch) {
        super(launch.getGift().getDisplay().getPath());

        this.launch = launch;
        this.display = launch.getGift().getDisplay().copy();

        setInteractive(false);
        setWorldRenderDistance(128);
        setEnableFrustumCulling(false);

        setOrigin(new V3());
        setSize(new V3());
        setScale(display.getScale() * 0.65);

        if (display.getAnimation() != null) {
            setAnimation(display.getAnimation());
        }

        updatePosition();

        registerEvent(
                PreTransformEvent.class,
                event -> updatePosition()
        );
    }

    private void updatePosition() {
        double ticks = (System.nanoTime() - appearedAt) / 50_000_000.0;

        ticks = Math.min(ticks, launch.getSettings().getMaxFlightTicks());

        double velocityX = launch.getVelocityX();
        double velocityZ = launch.getVelocityZ();

        double currentVelocityY = launch.getVelocityY() - launch.getSettings().getGravity() * ticks;

        setPos(new V3(
                GiftThrowMath.position(
                        launch.getX(),
                        velocityX,
                        ticks
                ),
                GiftThrowMath.positionY(
                        launch.getY(),
                        launch.getVelocityY(),
                        launch.getSettings().getGravity(),
                        ticks
                ),
                GiftThrowMath.position(
                        launch.getZ(),
                        velocityZ,
                        ticks
                )
        ));

        double horizontalSpeed = Math.hypot(velocityX, velocityZ);

        double pitch = -Math.toDegrees(Math.atan2(currentVelocityY, horizontalSpeed));

        double yaw = Math.toDegrees(Math.atan2(-velocityX, velocityZ));

        setRotation(new V3(
                pitch * 0.35,
                yaw + ticks * 0.7,
                Math.sin(ticks * 0.12) * 6
        ));
    }

    @Override
    public String getForceTexture() {
        return display == null ? null : display.getTexturePath();
    }

    public void dispose() {
        if (getModel() != null) {
            getModel().resetContext(getRenderId());
        }
    }
}