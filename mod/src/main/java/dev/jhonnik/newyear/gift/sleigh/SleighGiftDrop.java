package dev.jhonnik.newyear.gift.sleigh;

import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import gg.cristalix.enginex.element.model.type.WorldBedrockModel;
import gg.cristalix.enginex.event.tick.PreTransformEvent;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.WorldContext;

final class SleighGiftDrop extends WorldBedrockModel {

    private final ModelDisplay display;
    private final long startedAt = System.nanoTime();
    private final double x, y, z, targetX, targetY, targetZ;
    private final boolean hit;
    private boolean disposed;

    SleighGiftDrop(ModelDisplay display, double x, double y, double z, double[] target, boolean hit) {
        super(display.getPath());
        this.display = display;
        this.hit = hit;
        this.x = x;
        this.y = y;
        this.z = z;
        targetX = target[0] + (hit ? 0 : 3);
        targetY = target[1];
        targetZ = target[2] + (hit ? 0 : 2);
        setInteractive(false);
        setEnableFrustumCulling(false);
        setWorldRenderDistance(128);
        setScale(display.getScale() * 0.65);
        setPos(new V3(x, y, z));
        if (display.getAnimation() != null) {
            setAnimation(display.getAnimation());
        }
        registerEvent(PreTransformEvent.class, event -> update());
    }

    private double progress() {
        return Math.min(1, (System.nanoTime() - startedAt) / 1_100_000_000.0);
    }

    private void update() {
        double t = progress();
        setPos(new V3(x + (targetX - x) * t, y + (targetY - y) * t * t,
                z + (targetZ - z) * t));
        setRotation(new V3(t * 100, t * 240, t * 35));
        setAlpha(1 - Math.max(0, (t - 0.85) / 0.15));
    }

    boolean isHit() {
        return hit;
    }

    boolean isFinished() {
        return progress() >= 1;
    }

    @Override
    public String getForceTexture() {
        return display == null ? null : display.getTexturePath();
    }

    void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        WorldContext.get().removeChild(this);
        if (getModel() != null) {
            getModel().resetContext(getRenderId());
        }
    }
}
