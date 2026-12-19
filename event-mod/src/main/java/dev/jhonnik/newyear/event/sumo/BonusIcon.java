package dev.jhonnik.newyear.event.sumo;

import dev.matswuuu.simulator.SimulatorTexture;
import dev.matswuuu.simulator.element.menu.AbstractMenu;
import gg.cristalix.enginex.color.Color;
import gg.cristalix.enginex.element.Container;
import gg.cristalix.enginex.element.Image;
import gg.cristalix.enginex.element.Rectangle;
import gg.cristalix.enginex.element.Text;
import gg.cristalix.enginex.math.Relative;
import gg.cristalix.enginex.math.V3;

/**
 * The icon of a bonus with the time that is left under it: the texture of the bonus, or a colored square when the
 * server gave no texture. It is used on the screen and, turned to the camera, above the heads of other players.
 */
final class BonusIcon extends Container {

    static final int SIZE = 16;
    private static final double TIMER_SCALE = 0.7;

    private final Image image = new Image();
    private final Rectangle fallback = new Rectangle();
    private final Text timer = new Text();
    private String texture = "";

    BonusIcon() {
        setSize(new V3(SIZE, SIZE));
        setOrigin(new V3(0.5, 0.5, 0));
        image.setSize(new V3(SIZE, SIZE));
        fallback.setSize(new V3(SIZE, SIZE));
        timer.setColor(AbstractMenu.TEXT_PRIMARY);
        timer.setScale(TIMER_SCALE);
        timer.setOrigin(Relative.TOP);
        timer.setAlign(Relative.BOTTOM);
        addChild(fallback, image, timer);
    }

    /**
     * @param texture the texture of the bonus, empty for none
     * @param color   the color of the square that is drawn without a texture
     * @param time    the text under the icon
     */
    void show(String texture, Color color, String time) {
        boolean textured = texture != null && !texture.isEmpty();
        if (textured && !texture.equals(this.texture)) {
            this.texture = texture;
            image.setTexture(SimulatorTexture.resolve(texture));
        }
        image.setEnabled(textured);
        fallback.setEnabled(!textured);
        if (!textured) {
            fallback.setColor(color);
        }
        timer.setValue(time);
    }

}
