package dev.jhonnik.newyear.event.hydra;

import dev.jhonnik.newyear.event.common.HudAnchor;
import dev.matswuuu.simulator.SimulatorTexture;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;
import gg.cristalix.enginex.render.context.type.Overlay;

/**
 * The cold on the screen, the way games show it: a picture of frost that grows over the edges of the screen. The
 * colder the player is, the thicker it is and the closer to the middle it comes. The picture is the one of the
 * resource pack and nothing is drawn by hand, so it lies under the rest of the HUD like any other element and goes
 * away under an open menu.
 */
final class FrostVignette {

    private static final String TEXTURE = SimulatorTexture.BASE + "hydra/frost_vignette.png";
    /**
     * How much larger than the screen the picture is with the least frostbite, so its ice is out of the view, and
     * with all of it.
     */
    private static final double SPREAD_FROM = 1.3;
    private static final double SPREAD_TO = 1;
    /**
     * The least frostbite that is shown at all, so a trace of it does not tint the screen.
     */
    private static final double THRESHOLD = 0.04;
    /**
     * How fast the ice follows the frostbite, a second.
     */
    private static final double FOLLOW_RATE = 4;
    /**
     * Past this part of the frostbite the ice breathes, a warning that the player is about to freeze.
     */
    private static final double DANGER = 0.8;
    private static final double BREATH_SPEED = 5;
    private static final double BREATH_DEPTH = 0.12;

    private final HudAnchor root = new HudAnchor(Relative.CENTER, 0, 0);
    private final Image image = SimulatorTexture.image(SimulatorTexture.register(TEXTURE))
            .setOriginAndAlign(Relative.CENTER);

    private double target;
    private double shown;
    private double time;

    /**
     * Puts the picture on the screen under the rest of the HUD, so it has to be called before the others do it.
     */
    void init() {
        image.setInteractive(false);
        root.addChild(image);
        root.attach();
    }

    /**
     * @param part the frostbite of the player, 0 to 1
     */
    void setFrost(double part) {
        target = Math.max(0, Math.min(1, part));
        root.setShown(target >= THRESHOLD);
    }

    /**
     * Every frame: the ice follows the frostbite.
     */
    void frame(double seconds) {
        time += seconds;
        shown += (target - shown) * Math.min(1, seconds * FOLLOW_RATE);
        double spread = SPREAD_FROM + (SPREAD_TO - SPREAD_FROM) * shown;
        double breath = shown >= DANGER ? 1 - BREATH_DEPTH * (0.5 + 0.5 * Math.sin(time * BREATH_SPEED)) : 1;
        V3 screen = Overlay.get().getSize();
        image.setSize(new V3(screen.getX() * spread, screen.getY() * spread));
        image.setAlpha(Math.min(1, shown * 1.4) * breath);
    }

}
