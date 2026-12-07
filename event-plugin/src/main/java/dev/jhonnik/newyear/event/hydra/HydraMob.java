package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.hydra.config.FrostHydraConfig;
import dev.matswuuu.simulator.visual.display.model.ModelDisplay;
import org.bukkit.Location;

/**
 * The hydra on the arena: a model that stands on the hydra point. The clients draw it themselves, see
 * {@link FrostHydraPayload#BOSS}: a model of this size is not an entity of the server, as the client would stop
 * drawing an entity as soon as its box is out of the view. Nothing of the game is attached to it, the hits of the
 * snowballs are checked against a box around the body, see {@link #contains}, and against the boxes of the heads.
 */
final class HydraMob {

    private final Location at;
    private final double halfWidth;
    private final double height;
    private final double modelYaw;
    private final ModelDisplay display = new ModelDisplay();

    HydraMob(Location at, FrostHydraConfig.Boss settings, String animation) {
        this.at = at.clone();
        halfWidth = settings.getHitboxRadius();
        height = settings.getHitboxHeight();
        modelYaw = settings.getModelYaw();
        display.setPath(settings.getModel().getPath());
        display.setTexturePath(settings.getModel().getTexturePath());
        display.setScale(settings.getModel().getScale());
        display.setAnimation(animation);
    }

    void animate(String animation) {
        display.setAnimation(animation);
    }

    /**
     * The model as the clients draw it now, a copy that does not change with the animation.
     */
    ModelDisplay display() {
        return display.copy();
    }

    double[] position() {
        return new double[]{at.getX(), at.getY(), at.getZ()};
    }

    double modelYaw() {
        return modelYaw;
    }

    boolean contains(double x, double y, double z) {
        return Math.abs(x - at.getX()) <= halfWidth && Math.abs(z - at.getZ()) <= halfWidth
                && y >= at.getY() && y <= at.getY() + height;
    }

}
